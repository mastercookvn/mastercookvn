package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.transaction.TestTransaction;

public abstract class CommittedContractWorkflowFixture extends ContractWorkflowFixture {
	private boolean committed;

	private UUID customer;

	private UUID dish;

	private UUID category;

	private UUID equipment;

	protected void commitFixture() {
		customer = jdbc.queryForObject("select customer_id from orders where id = ?", UUID.class, issued.orderId());
		dish = issued.issuedMeals().getFirst().dishes().getFirst().dishId();
		category = jdbc.queryForObject("select category_id from dishes where id = ?", UUID.class, dish);
		equipment = jdbc.queryForObject("select equipment_type_id from meal_manual_equipment where meal_id = ?",
				UUID.class, issued.issuedMeals().getFirst().mealId());
		TestTransaction.flagForCommit();
		TestTransaction.end();
		committed = true;
	}


	protected static <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
		var ready = new CountDownLatch(2);
		var start = new CountDownLatch(1);
		try (var executor = Executors.newFixedThreadPool(2)) {
			var futures = List.of(first, second).stream().map(work -> executor.submit(() -> {
				try {
					ready.countDown();
					if (!start.await(10, TimeUnit.SECONDS)) {
						throw new IllegalStateException("Race start timed out");
					}
					return work.call();
				} finally {
					SecurityContextHolder.clearContext();
				}
			})).toList();
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			return List.of(futures.getFirst().get(30, TimeUnit.SECONDS), futures.getLast().get(30, TimeUnit.SECONDS));
		}
	}


	@AfterEach
	void removeCommittedFixture() {
		if (!committed) {
			return;
		}
		TestTransaction.start();
		jdbc.update(
				"delete from sepay_gateway_events where request_id in (select id from online_payment_requests where contract_id = ?)",
				issued.id());
		jdbc.update(
				"delete from sepay_payment_events where request_id in (select id from online_payment_requests where contract_id = ?)",
				issued.id());
		jdbc.update(
				"delete from online_payment_allocations where request_id in (select id from online_payment_requests where contract_id = ?)",
				issued.id());
		jdbc.update("delete from online_payment_requests where contract_id = ?", issued.id());
		jdbc.update("""
				delete from payment_refund_obligations where allocation_id in
				(select a.id from payment_allocations a join payment_transactions t on t.id = a.transaction_id
				where t.contract_id = ?)
				""", issued.id());
		jdbc.update("delete from manual_payment_requests where contract_id = ?", issued.id());
		jdbc.update("delete from refund_requests where contract_id = ?", issued.id());
		jdbc.update("""
				delete from payment_allocations where transaction_id in
				(select id from payment_transactions where contract_id = ?)
				""", issued.id());
		jdbc.update("delete from payment_transactions where contract_id = ?", issued.id());
		removeEvidence();
		jdbc.update("""
				delete from cancellation_commands where cancellation_request_id in
				(select id from cancellation_requests where order_id = ?)
				""", issued.orderId());
		jdbc.update("delete from cancellation_requests where order_id = ?", issued.orderId());
		jdbc.update("delete from meal_cancellations where meal_id in (select id from meals where order_id = ?)",
				issued.orderId());
		jdbc.update("""
				delete from document_confirmations where addendum_id in
				(select id from addenda where contract_id = ?)
				""", issued.id());
		jdbc.update("delete from document_confirmations where contract_id = ?", issued.id());
		jdbc.update("delete from addendum_requests where addendum_id in (select id from addenda where contract_id = ?)",
				issued.id());
		jdbc.update("delete from addendum_versions where addendum_id in (select id from addenda where contract_id = ?)",
				issued.id());
		jdbc.update("delete from addenda where contract_id = ?", issued.id());
		jdbc.update("delete from contract_issuance_requests where contract_id = ?", issued.id());
		for (var meal : issued.issuedMeals()) {
			for (var table : List.of("review_requests", "reviews", "settlement_commands", "settlement_events",
					"meal_settlements", "equipment_reservations", "staff_capacity_reservations",
					"meal_compensation_prices", "meal_manual_equipment", "meal_planned_staff", "meal_dishes",
					"meal_services", "meal_prices", "order_short_menu_warnings")) {
				jdbc.update("delete from " + table + " where meal_id = ?", meal.mealId());
			}
			jdbc.update("delete from survey_answers where survey_id in (select id from site_surveys where meal_id = ?)",
					meal.mealId());
			jdbc.update("delete from site_surveys where meal_id = ?", meal.mealId());
		}
		jdbc.update("delete from booking_requests where order_id = ?", issued.orderId());
		jdbc.update("delete from meal_progress_commands where meal_id in (select id from meals where order_id = ?)",
				issued.orderId());
		jdbc.update("delete from meal_progress_events where meal_id in (select id from meals where order_id = ?)",
				issued.orderId());
		jdbc.update("delete from meals where order_id = ?", issued.orderId());
		jdbc.update("delete from contracts where id = ?", issued.id());
		jdbc.update("delete from orders where id = ?", issued.orderId());
		jdbc.update("delete from accounts where id = ?", ACTOR);
		jdbc.update("delete from customers where id = ?", customer);
		jdbc.update("delete from dishes where id = ?", dish);
		jdbc.update("delete from dish_categories where id = ?", category);
		jdbc.update("delete from equipment_types where id = ?", equipment);
		TestTransaction.flagForCommit();
		TestTransaction.end();
	}


	protected void removeEvidence() {
	}
}
