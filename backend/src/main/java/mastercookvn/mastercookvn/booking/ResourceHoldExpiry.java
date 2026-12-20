package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class ResourceHoldExpiry {
	private final ResourceCapacityGuard guard;

	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	private final EntityManager entities;

	public ResourceHoldExpiry(ResourceCapacityGuard guard, JdbcTemplate jdbc, BusinessClock clock,
			EntityManager entities) {
		this.guard = guard;
		this.jdbc = jdbc;
		this.clock = clock;
		this.entities = entities;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void expire() {
		guard.lock();
		entities.flush();
		OffsetDateTime now = clock.now();
		var orders = jdbc.queryForList("""
				select order_id from contracts
				where status = 'AWAITING_CONFIRMATION_AND_DEPOSIT' and deposit_deadline <= ?
				order by order_id
				""", UUID.class, now);
		for (UUID order : orders) {
			expireOrder(order, now);
		}
		jdbc.update("""
				update equipment_reservations set status = 'RELEASED'
				where status = 'TEMPORARY' and temporary_expires_at <= ? and not issued
				""", now);
		jdbc.update("""
				update staff_capacity_reservations set status = 'RELEASED'
				where status = 'TEMPORARY' and temporary_expires_at <= ?
				""", now);
	}


	private void expireOrder(UUID order, OffsetDateTime now) {
		jdbc.queryForObject("select id from orders where id = ? for update", UUID.class, order);
		jdbc.queryForList("select id from contracts where order_id = ? order by id for update", UUID.class, order);
		jdbc.queryForList("select id from meals where order_id = ? order by id for update", UUID.class, order);
		jdbc.update("""
				update contracts set status = 'EXPIRED'
				where order_id = ? and status = 'AWAITING_CONFIRMATION_AND_DEPOSIT' and deposit_deadline <= ?
				""", order, now);
		jdbc.update("update orders set status = 'EXPIRED' where id = ? and status = 'ACCEPTED'", order);
		jdbc.update("""
				insert into payment_refund_obligations(allocation_id,amount,reason)
				select a.id,a.amount,'Hợp đồng hết hạn; không khôi phục giữ chỗ'
				from payment_allocations a join payment_transactions t on t.id = a.transaction_id
				join contracts c on c.id = t.contract_id
				where c.order_id = ? and c.status = 'EXPIRED' and t.type = 'PAYMENT' and t.status = 'SUCCEEDED'
				on conflict (allocation_id) do nothing
				""", order);
		jdbc.update("""
				update equipment_reservations set status = 'RELEASED'
				where meal_id in (select id from meals where order_id = ?) and not issued and status <> 'RELEASED'
				""", order);
		jdbc.update("""
				update staff_capacity_reservations set status = 'RELEASED'
				where meal_id in (select id from meals where order_id = ?)
				""", order);
		jdbc.update("""
				update staff_assignments set status = 'CANCELLED'
				where meal_id in (select id from meals where order_id = ?) and status <> 'CANCELLED'
				""", order);
	}
}
