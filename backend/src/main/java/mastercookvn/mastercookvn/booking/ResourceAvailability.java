package mastercookvn.mastercookvn.booking;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.booking.BookingDtos.AvailabilityView;
import mastercookvn.mastercookvn.booking.BookingDtos.BookingWarning;
import mastercookvn.mastercookvn.booking.BookingDtos.EquipmentAvailability;
import mastercookvn.mastercookvn.booking.BookingDtos.MealAvailability;
import mastercookvn.mastercookvn.booking.BookingDtos.StaffAvailability;
import mastercookvn.mastercookvn.booking.EquipmentDemand.MealSize;
import mastercookvn.mastercookvn.equipment.EquipmentReservationRepository;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.equipment.EquipmentTypeRepository;
import mastercookvn.mastercookvn.equipment.ReservationWindow;
import mastercookvn.mastercookvn.equipment.ReservedQuantity;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.BookingRules;
import mastercookvn.mastercookvn.staffing.PositionCount;
import mastercookvn.mastercookvn.staffing.Staff;
import mastercookvn.mastercookvn.staffing.StaffRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Checks whether equipment and staff suffice for every meal of an order (UC-DT-04, BR07, BR12, BR13). Nothing is
 * reserved here.
 * <p>
 * Equipment: the meal's need per type is compared with usable stock (owned minus damaged) less the quantities held
 * in overlapping windows by other orders (confirmed holds and unexpired temporary holds) and needed by other meals of
 * the same order. Issued stock is counted once, as held, not also as missing from the shelf.
 * <p>
 * Staff: there is no separate staff hold. Planned headcount per position (the suggestion when not entered) is
 * compared with active staff of that position less the planned headcount of meals that hold capacity and whose staff
 * windows (start minus TS18 to end) come closer than the minimum rest (TS21) to this meal's window.
 */
@Component
@Profile("!api-review")
class ResourceAvailability {
	private static final UUID NO_TYPE = new UUID(0, 0);

	private final MealRepository mealRepository;

	private final MealEquipmentDemandRepository demandRepository;

	private final EquipmentTypeRepository typeRepository;

	private final EquipmentReservationRepository reservationRepository;

	private final StaffRepository staffRepository;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	ResourceAvailability(MealRepository mealRepository, MealEquipmentDemandRepository demandRepository,
			EquipmentTypeRepository typeRepository, EquipmentReservationRepository reservationRepository,
			StaffRepository staffRepository) {
		this.mealRepository = mealRepository;
		this.demandRepository = demandRepository;
		this.typeRepository = typeRepository;
		this.reservationRepository = reservationRepository;
		this.staffRepository = staffRepository;
	}


	/**
	 * @param meals the order's meals that are not cancelled, in meal order; each must have a resource plan
	 */
	Assessment assess(Order order, List<Meal> meals, OffsetDateTime now, BookingRules rules) {
		for (int index = 0; index < meals.size(); index++) {
			if (meals.get(index).getEquipmentStartsAt() == null) {
				throw new ResourcePlanMissingException(index);
			}
		}
		if (meals.isEmpty()) {
			return new Assessment(new AvailabilityView(order.getId(), now, true, List.of(), List.of()), Map.of(),
					Map.of(), List.of());
		}
		Map<UUID, Map<UUID, Integer>> manual = new HashMap<>();
		demandRepository.findByMealIds(meals.stream().map(Meal::getId).toList())
				.forEach(demand -> manual.computeIfAbsent(demand.getMeal().getId(), id -> new HashMap<>())
						.put(demand.getEquipmentType().getId(), demand.getQuantity()));
		List<UUID> manualTypeIds = manual.values().stream().flatMap(quantities -> quantities.keySet().stream())
				.distinct().toList();
		List<EquipmentType> types = typeRepository.findActiveOrIdIn(manualTypeIds.isEmpty() ? List.of(NO_TYPE) : manualTypeIds);

		Map<UUID, Map<UUID, Integer>> required = new LinkedHashMap<>();
		Map<UUID, Map<StaffPosition, Integer>> planned = new HashMap<>();
		for (Meal meal : meals) {
			required.put(meal.getId(), requiredEquipment(meal, types, manual.getOrDefault(meal.getId(), Map.of()), rules));
			planned.put(meal.getId(), plannedStaff(meal, rules));
		}

		Map<StaffPosition, Long> activeStaff = staffRepository.countByPositionWithStatus(Staff.ACTIVE_STATUS).stream()
				.collect(Collectors.toMap(PositionCount::position, PositionCount::count));
		Map<UUID, EquipmentType> typesById = types.stream()
				.collect(Collectors.toMap(EquipmentType::getId, Function.identity()));
		List<MealAvailability> results = new ArrayList<>();
		List<BookingWarning> warnings = new ArrayList<>();
		List<String> shortages = new ArrayList<>();
		for (int index = 0; index < meals.size(); index++) {
			Meal meal = meals.get(index);
			List<EquipmentAvailability> equipment = equipment(order, meals, index, required, typesById, now);
			List<StaffAvailability> staff = staff(order, meals, index, planned, activeStaff, now, rules);
			OffsetDateTime staffStartsAt = meal.getStartsAt().minusHours(rules.staffArrivalBeforeHours());
			collectFindings(index, meal, equipment, staff, warnings, shortages);
			if (Duration.between(staffStartsAt, meal.getEndsAt()).toMinutes() > rules.maximumWorkingHoursPerDay() * 60L) {
				warnings.add(new BookingWarning("STAFF_WINDOW_EXCEEDS_DAILY_LIMIT", index, meal.getId(),
						"Bữa " + (index + 1) + ": khung nhân sự dài hơn " + rules.maximumWorkingHoursPerDay()
								+ " giờ, cần chia ca."));
			}
			boolean sufficient = equipment.stream().allMatch(line -> line.shortage() == 0)
					&& staff.stream().allMatch(line -> line.shortage() == 0);
			results.add(new MealAvailability(meal.getId(), sufficient, staffStartsAt, meal.getEndsAt(), equipment,
					staff));
		}
		AvailabilityView view = new AvailabilityView(order.getId(), now, shortages.isEmpty(), results, warnings);
		return new Assessment(view, required, typesById, shortages);
	}


	private static Map<UUID, Integer> requiredEquipment(Meal meal, List<EquipmentType> types,
			Map<UUID, Integer> manual, BookingRules rules) {
		Map<UUID, Integer> needs = new LinkedHashMap<>();
		MealSize size = new MealSize(meal.getServingTables(), meal.getSetupTables());
		for (EquipmentType type : types) {
			if (!type.isActive() && !manual.containsKey(type.getId())) {
				continue;
			}
			int quantity = EquipmentDemand.required(type, size, manual.get(type.getId()),
					rules.defaultEquipmentReserveRate());
			if (quantity > 0) {
				needs.put(type.getId(), quantity);
			}
		}
		return needs;
	}


	private static Map<StaffPosition, Integer> plannedStaff(Meal meal, BookingRules rules) {
		Map<StaffPosition, Integer> planned = new EnumMap<>(
				StaffSuggestion.suggest(meal.getServingTables(), meal.getSetupTables(), rules));
		planned.putAll(meal.getPlannedStaffByPosition());
		return planned;
	}


	private List<EquipmentAvailability> equipment(Order order, List<Meal> meals, int index,
			Map<UUID, Map<UUID, Integer>> required, Map<UUID, EquipmentType> types, OffsetDateTime now) {
		Meal meal = meals.get(index);
		ReservationWindow window = new ReservationWindow(meal.getEquipmentStartsAt(), meal.getEquipmentEndsAt());
		Map<UUID, Long> heldByOthers = reservationRepository.reservedByOtherOrders(order.getId(), window, now).stream()
				.collect(Collectors.toMap(ReservedQuantity::equipmentTypeId, ReservedQuantity::quantity));
		List<EquipmentAvailability> lines = new ArrayList<>();
		for (Map.Entry<UUID, Integer> need : required.get(meal.getId()).entrySet()) {
			EquipmentType type = types.get(need.getKey());
			long sameOrder = 0;
			for (Meal other : meals) {
				if (other != meal && other.getEquipmentStartsAt().isBefore(meal.getEquipmentEndsAt())
						&& other.getEquipmentEndsAt().isAfter(meal.getEquipmentStartsAt())) {
					sameOrder += required.get(other.getId()).getOrDefault(type.getId(), 0);
				}
			}
			int usable = type.getOwned() - type.getDamaged();
			int overlapping = Math.toIntExact(heldByOthers.getOrDefault(type.getId(), 0L) + sameOrder);
			int available = Math.max(0, usable - overlapping);
			int shortage = Math.max(0, need.getValue() - available);
			boolean belowMinimum = available - need.getValue() < type.getMinimum();
			lines.add(new EquipmentAvailability(type.getId(), type.getName(), need.getValue(), usable, overlapping,
					available, shortage, belowMinimum));
		}
		return lines;
	}


	private List<StaffAvailability> staff(Order order, List<Meal> meals, int index,
			Map<UUID, Map<StaffPosition, Integer>> planned, Map<StaffPosition, Long> activeStaff, OffsetDateTime now,
			BookingRules rules) {
		Meal meal = meals.get(index);
		int arrival = rules.staffArrivalBeforeHours();
		int rest = rules.minimumRestHoursBetweenShifts();
		// Another meal conflicts when its staff window [start - arrival, end] comes within the rest period of ours.
		OffsetDateTime startsBefore = meal.getEndsAt().plusHours((long) rest + arrival);
		OffsetDateTime endsAfter = meal.getStartsAt().minusHours((long) arrival + rest);
		Map<StaffPosition, Integer> busy = new EnumMap<>(StaffPosition.class);
		for (Meal other : mealRepository.findHoldingStaffBetween(order.getId(), startsBefore, endsAfter, now)) {
			plannedStaff(other, rules).forEach((position, quantity) -> busy.merge(position, quantity, Integer::sum));
		}
		for (Meal other : meals) {
			if (other != meal && other.getStartsAt().isBefore(startsBefore) && other.getEndsAt().isAfter(endsAfter)) {
				planned.get(other.getId()).forEach((position, quantity) -> busy.merge(position, quantity, Integer::sum));
			}
		}
		Map<StaffPosition, Integer> suggested = StaffSuggestion.suggest(meal.getServingTables(), meal.getSetupTables(),
				rules);
		List<StaffAvailability> lines = new ArrayList<>();
		for (StaffPosition position : StaffPosition.values()) {
			int wanted = planned.get(meal.getId()).getOrDefault(position, 0);
			int suggestion = suggested.getOrDefault(position, 0);
			if (wanted == 0 && suggestion == 0) {
				continue;
			}
			int available = (int) Math.max(0,
					activeStaff.getOrDefault(position, 0L) - busy.getOrDefault(position, 0));
			lines.add(new StaffAvailability(ApiTypes.StaffPosition.valueOf(position.name()), suggestion, wanted,
					available, Math.max(0, wanted - available)));
		}
		return lines;
	}


	private static void collectFindings(int index, Meal meal, List<EquipmentAvailability> equipment,
			List<StaffAvailability> staff, List<BookingWarning> warnings, List<String> shortages) {
		String prefix = "Bữa " + (index + 1) + ": ";
		for (EquipmentAvailability line : equipment) {
			if (line.shortage() > 0) {
				shortages.add(prefix + "thiếu " + line.shortage() + " " + line.name());
			} else if (line.belowMinimum()) {
				warnings.add(new BookingWarning("EQUIPMENT_BELOW_MINIMUM", index, meal.getId(),
						prefix + line.name() + " còn dưới tồn tối thiểu sau khi phục vụ bữa này."));
			}
		}
		for (StaffAvailability line : staff) {
			if (line.shortage() > 0) {
				shortages.add(prefix + "thiếu " + line.shortage() + " nhân sự " + positionName(line.position()));
			}
		}
	}


	private static String positionName(ApiTypes.StaffPosition position) {
		return switch (position) {
			case SERVER -> "phục vụ";
			case COOK -> "bếp";
			case DRIVER -> "bốc vác, vận chuyển";
			case COUNTER -> "kiểm đếm";
		};
	}


	/**
	 * @param required equipment quantity needed per meal id and equipment type id, used for the holds
	 */
	record Assessment(AvailabilityView view, Map<UUID, Map<UUID, Integer>> required,
			Map<UUID, EquipmentType> types, List<String> shortages) {
		Assessment {
			required = Map.copyOf(required);
			types = Map.copyOf(types);
			shortages = List.copyOf(shortages);
		}
	}
}
