package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class EquipmentCapacity {
	private final EntityManager entities;

	private final JdbcTemplate jdbc;

	public EquipmentCapacity(EntityManager entities, JdbcTemplate jdbc) {
		this.entities = entities;
		this.jdbc = jdbc;
	}


	Map<UUID, List<BookingDtos.EquipmentAvailability>> evaluate(List<Meal> meals, BusinessSettingsInput policy,
			OffsetDateTime now) {
		return evaluate(new Evaluation(meals, Map.of()), policy, now);
	}


	Map<UUID, List<BookingDtos.EquipmentAvailability>> evaluate(Evaluation evaluation, BusinessSettingsInput policy,
			OffsetDateTime now) {
		var meals = evaluation.meals();
		var catalog = entities.createQuery("select t from EquipmentType t order by t.id", EquipmentType.class)
				.getResultList();
		catalog.forEach(entities::refresh);
		var ids = meals.stream().map(Meal::getId).collect(Collectors.toSet());
		var occupied = jdbc.query("""
				select meal_id, equipment_type_id, quantity, starts_at, ends_at from equipment_reservations
				where status = 'CONFIRMED' or (status = 'TEMPORARY' and temporary_expires_at > ?)
				""",
				(row, index) -> new Demand(row.getObject("meal_id", UUID.class),
						row.getObject("equipment_type_id", UUID.class), row.getInt("quantity"),
						new Window(row.getObject("starts_at", OffsetDateTime.class),
								row.getObject("ends_at", OffsetDateTime.class))),
				now);
		var held = occupied.stream()
				.filter(demand -> ids.contains(demand.meal()) && !evaluation.proposed().containsKey(demand.meal()))
				.collect(Collectors.groupingBy(Demand::meal,
						Collectors.toMap(Demand::type, Demand::quantity, Math::addExact)));
		var heldTypes = occupied.stream().filter(demand -> ids.contains(demand.meal())).map(Demand::type)
				.collect(Collectors.toSet());
		var types = catalog.stream().filter(type -> type.isActive() || heldTypes.contains(type.getId())).toList();
		var competing = occupied.stream().filter(demand -> !ids.contains(demand.meal()))
				.collect(Collectors.toCollection(java.util.ArrayList::new));
		for (Meal meal : meals) {
			requireWindow(meal, policy);
			requireManualTypes(meal, catalog);
			for (EquipmentType type : types) {
				competing.add(new Demand(meal.getId(), type.getId(),
						required(type, meal, policy, new Holdings(held, evaluation.proposed())),
						new Window(meal.getEquipmentStartsAt(), meal.getEquipmentEndsAt())));
			}
		}
		return meals.stream().collect(Collectors.toMap(Meal::getId, meal -> types.stream().map(type -> {
			int required = required(type, meal, policy, new Holdings(held, evaluation.proposed()));
			int reserved = peakOthers(competing, meal, type.getId());
			int usable = type.getOwned() - type.getDamaged();
			return BookingDtos.EquipmentAvailability.builder().equipmentTypeId(type.getId()).name(type.getName())
					.required(required).usableOwned(usable).overlappingReserved(reserved)
					.available(Math.max(0, usable - reserved)).shortage(Math.max(0, required + reserved - usable))
					.belowMinimum(type.getReady() < type.getMinimum()).build();
		}).toList()));
	}


	private static void requireManualTypes(Meal meal, List<EquipmentType> catalog) {
		if (meal.getOrder().getStatus() == mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus.ACCEPTED) {
			return;
		}
		var active = catalog.stream().filter(EquipmentType::isActive).map(EquipmentType::getId)
				.collect(Collectors.toSet());
		boolean unavailable = meal.getResourcePlan().getManualEquipment().entrySet().stream()
				.anyMatch(item -> item.getValue() > 0 && !active.contains(item.getKey()));
		if (unavailable) {
			throw new BookingConflictException("Dụng cụ nhập tay đã ngưng sử dụng hoặc không còn tồn tại.");
		}
	}


	private static int required(EquipmentType type, Meal meal, BusinessSettingsInput policy, Holdings held) {
		if (meal.getOrder().getStatus() == mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus.ACCEPTED
				&& !held.proposed().containsKey(meal.getId())) {
			return held.quantities().getOrDefault(meal.getId(), Map.of()).getOrDefault(type.getId(), 0);
		}
		var proposed = held.proposed().getOrDefault(meal.getId(),
				new ResourceCapacityEvaluation.Proposed(meal.getServingTables(), meal.getSetupTables()));
		return type.isActive() ? quantity(type, meal, policy, proposed) : 0;
	}


	private static void requireWindow(Meal meal, BusinessSettingsInput policy) {
		if (meal.getEquipmentStartsAt() == null || meal.getEquipmentEndsAt() == null
				|| meal.getEquipmentStartsAt().isAfter(meal.getStartsAt()) || meal.getEquipmentEndsAt()
						.isBefore(meal.getEndsAt().plusHours(policy.equipmentCleaningBufferHours()))) {
			throw new InvalidBookingException("Khung dụng cụ phải bao phủ bữa tiệc và thời gian vệ sinh.");
		}
	}


	private static int quantity(EquipmentType type, Meal meal, BusinessSettingsInput policy,
			ResourceCapacityEvaluation.Proposed proposed) {
		if (type.getBasis() == mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis.MANUAL) {
			return meal.getResourcePlan().getManualEquipment().getOrDefault(type.getId(), 0);
		}
		int basis = switch (type.getBasis()) {
			case PERSON -> Math.multiplyExact(proposed.servingTables(), 10);
			case SETUP_TABLE -> proposed.setupTables();
			case MEAL -> 1;
			case MANUAL -> throw new IllegalStateException("Manual demand is resolved separately");
		};
		BigDecimal reserve = type.getReserve() == null ? policy.defaultEquipmentReserveRate() : type.getReserve();
		return type.getRate().multiply(BigDecimal.valueOf(basis)).multiply(BigDecimal.ONE.add(reserve))
				.setScale(0, RoundingMode.CEILING).intValueExact();
	}


	private static int peakOthers(List<Demand> demands, Meal meal, UUID type) {
		var relevant = demands.stream().filter(item -> item.type().equals(type) && !item.meal().equals(meal.getId()))
				.filter(item -> item.window().start().isBefore(meal.getEquipmentEndsAt())
						&& item.window().end().isAfter(meal.getEquipmentStartsAt()))
				.toList();
		var points = new java.util.ArrayList<OffsetDateTime>();
		points.add(meal.getEquipmentStartsAt());
		relevant.stream().map(item -> item.window().start()).filter(time -> time.isAfter(meal.getEquipmentStartsAt()))
				.forEach(points::add);
		return points.stream()
				.mapToInt(time -> relevant.stream()
						.filter(item -> !item.window().start().isAfter(time) && item.window().end().isAfter(time))
						.mapToInt(Demand::quantity).reduce(0, Math::addExact))
				.max().orElse(0);
	}

	private record Window(OffsetDateTime start, OffsetDateTime end) {
	}

	private record Demand(UUID meal, UUID type, int quantity, Window window) {
	}

	record Evaluation(List<Meal> meals, Map<UUID, ResourceCapacityEvaluation.Proposed> proposed) {
	}

	private record Holdings(Map<UUID, Map<UUID, Integer>> quantities,
			Map<UUID, ResourceCapacityEvaluation.Proposed> proposed) {
	}
}
