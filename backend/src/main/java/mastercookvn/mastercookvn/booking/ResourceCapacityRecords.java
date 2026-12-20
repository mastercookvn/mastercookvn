package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ResourceCapacityRecords {
	private final JdbcTemplate jdbc;

	private final EntityManager entities;

	private final BusinessClock clock;

	public ResourceCapacityRecords(JdbcTemplate jdbc, EntityManager entities, BusinessClock clock) {
		this.jdbc = jdbc;
		this.entities = entities;
		this.clock = clock;
	}


	public void reject(UUID orderId, String reason, mastercookvn.mastercookvn.accounts.Account actor,
			OffsetDateTime now) {
		var meals = lockOrder(orderId);
		var order = entities.find(Order.class, orderId);
		if (order.getStatus() != OrderStatus.PENDING) {
			throw new BookingConflictException("Chỉ từ chối đơn đang chờ.");
		}
		order.setStatus(OrderStatus.REJECTED);
		order.setRejectionReason(reason);
		jdbc.update("update orders set rejected_by_id = ?, rejected_at = ? where id = ?", actor.getId(), now, orderId);
		for (var meal : meals) {
			meal.setStatus(mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus.CANCELLED);
			meal.setStatusUpdatedBy(actor);
			meal.setStatusUpdatedAt(now);
		}
	}


	public List<Meal> lockOrder(UUID order) {
		entities.flush();
		var states = jdbc.queryForList("select status from orders where id = ? for update", String.class, order);
		if (states.isEmpty()) {
			throw new BookingNotFoundException();
		}
		entities.refresh(entities.find(Order.class, order));
		jdbc.queryForList("select id from contracts where order_id = ? order by id for update", UUID.class, order);
		var ids = jdbc.queryForList("select id from meals where order_id = ? order by id for update", UUID.class,
				order);
		return ids.stream().map(id -> {
			Meal meal = entities.find(Meal.class, id);
			entities.refresh(meal);
			return meal;
		}).toList();
	}


	void requireReservable(UUID order, UUID contract, OffsetDateTime expires) {
		if (expires == null || !expires.isAfter(clock.now())) {
			throw new BookingConflictException("Hạn giữ tài nguyên phải ở tương lai.");
		}
		var state = jdbc.queryForObject("select status from orders where id = ?", String.class, order);
		if (!OrderStatus.PENDING.name().equals(state) && !OrderStatus.ACCEPTED.name().equals(state)) {
			throw new BookingConflictException("Đơn không còn được giữ tài nguyên.");
		}
		Integer matching = jdbc.queryForObject("""
				select count(*) from contracts where id = ? and order_id = ?
				and status = 'AWAITING_CONFIRMATION_AND_DEPOSIT' and deposit_deadline = ?
				""", Integer.class, contract, order, expires);
		if (!Integer.valueOf(1).equals(matching)) {
			throw new BookingConflictException("Hợp đồng hoặc hạn giữ không khớp với đơn.");
		}
	}


	void reserveEquipment(Meal meal, List<BookingDtos.EquipmentAvailability> equipment, OffsetDateTime expires) {
		jdbc.update("delete from equipment_reservations where meal_id = ? and not issued", meal.getId());
		for (var item : equipment) {
			if (item.required() > 0) {
				jdbc.update("""
						insert into equipment_reservations(id, meal_id, equipment_type_id, quantity, starts_at,
							ends_at, status, temporary_expires_at, issued)
						values (?, ?, ?, ?, ?, ?, 'TEMPORARY', ?, false)
						""", UUID.randomUUID(), meal.getId(), item.equipmentTypeId(), item.required(),
						meal.getEquipmentStartsAt(), meal.getEquipmentEndsAt(), expires);
			}
		}
	}


	void reserveStaff(Meal meal, UUID contract, BookingDtos.MealAvailability view, OffsetDateTime expires) {
		jdbc.update("delete from staff_capacity_reservations where meal_id = ?", meal.getId());
		for (var item : view.staff()) {
			if (item.planned() > 0) {
				jdbc.update("""
						insert into staff_capacity_reservations(meal_id, contract_id, position, quantity, starts_at,
							ends_at, status, temporary_expires_at)
						values (?, ?, ?, ?, ?, ?, 'TEMPORARY', ?)
						""", meal.getId(), contract, item.position().name(), item.planned(), view.staffStartsAt(),
						view.staffEndsAt(), expires);
			}
		}
	}
}
