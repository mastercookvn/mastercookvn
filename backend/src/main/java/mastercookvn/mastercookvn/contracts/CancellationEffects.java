package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.contracts.ContractDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationEffects {
	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	public CancellationEffects(JdbcTemplate jdbc, BusinessClock clock) {
		this.jdbc = jdbc;
		this.clock = clock;
	}


	public void apply(CancellationView value, UUID actor) {
		for (var meal : value.meals()) {
			jdbc.update(
					"""
							insert into meal_cancellations(id,meal_id,recorded_by_id,requested_at,reason,hours_remaining,
							refund_basis_deposit,excess_prepayment,refund_rate,processing_fee,refund_amount,retained_amount,agreed_additional_charge,agreement_notes)
							values (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
							""",
					UUID.randomUUID(), meal.mealId(), value.recordedById(), value.requestedAt(), value.reason(),
					meal.hoursRemaining(), meal.refundBasisDeposit(), meal.excessPrepayment(), meal.refundRate(),
					meal.processingFee(), meal.refundAmount(), meal.retainedAmount(), meal.agreedAdditionalCharge(),
					meal.agreementNotes());
			jdbc.update(
					"update meals set status = 'CANCELLED',status_updated_by_id = ?,status_updated_at = ? where id = ?",
					actor, clock.now(), meal.mealId());
			jdbc.update("update equipment_reservations set status = 'RELEASED' where meal_id = ? and issued = false",
					meal.mealId());
			jdbc.update("update staff_capacity_reservations set status = 'RELEASED' where meal_id = ?", meal.mealId());
			jdbc.update("update staff_assignments set status = 'CANCELLED' where meal_id = ?", meal.mealId());
			cancelAddenda(meal.mealId(), actor);
		}
		jdbc.update("""
				update orders set status = 'CANCELLED' where id = ?
				and not exists(select 1 from meals where order_id = ? and status <> 'CANCELLED')
				""", value.orderId(), value.orderId());
		jdbc.update("""
				update contracts set status = 'CANCELLED' where order_id = ?
				and not exists(select 1 from meals where order_id = ? and status <> 'CANCELLED')
				""", value.orderId(), value.orderId());
		jdbc.update("update cancellation_requests set confirmed_at = ?,confirmed_by_id = ? where id = ?", clock.now(),
				actor, value.id());
	}


	private void cancelAddenda(UUID meal, UUID actor) {
		jdbc.update("""
				update addendum_versions v set cancelled_at = ?,cancelled_by_id = ?
				from addenda a where v.addendum_id = a.id and a.meal_id = ?
				and a.status in ('PENDING','AWAITING_EXTRA_DEPOSIT')
				""", clock.now(), actor, meal);
		jdbc.update(
				"update addenda set status = 'CANCELLED' where meal_id = ? and status in ('PENDING','AWAITING_EXTRA_DEPOSIT')",
				meal);
	}
}
