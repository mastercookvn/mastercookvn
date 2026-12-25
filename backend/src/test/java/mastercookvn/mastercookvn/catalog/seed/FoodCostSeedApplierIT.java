package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class FoodCostSeedApplierIT {
	private final CatalogSeedLoader loader = new CatalogSeedLoader();

	private final ValidatedCatalogSeed catalog = loader.load();

	private final OperationsSeed operations = loader.loadOperations();

	private final FoodCostSeed foodCost = loader.loadFoodCost(catalog);

	private CatalogSeedTestDatabase db;

	@BeforeEach
	void open() throws Exception {
		db = new CatalogSeedTestDatabase();
		db.migrate(null);
		db.insertExpectedAccounts();
	}


	@AfterEach
	void close() {
		if (db != null) {
			db.close();
		}
	}


	@Test
	void freshApplyPersistsSourceRecordsAndFoodCostDemoData() {
		var result = db.applier().apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(db.count("customers")).isEqualTo(1);
		assertThat(db.count("orders")).isEqualTo(2);
		assertThat(db.count("meals")).isEqualTo(2);
		assertThat(db.count("meal_dishes")).isEqualTo(4);
		assertThat(db.count("meal_prices")).isEqualTo(2);
		assertThat(db.count("ingredient_purchases")).isEqualTo(4);
		assertThat(db.count("ingredient_purchase_lines")).isEqualTo(13);
		assertThat(db.count("inventory_periods")).isEqualTo(3);
		assertThat(db.count("inventory_lines")).isEqualTo(catalog.ingredients().size() * 3);
		assertThat(db.count("business_settings")).isEqualTo(1);
		assertThat(db.count("deposit_refund_tiers")).isEqualTo(3);
		assertThat(db.count("target_food_cost_acceptances")).isEqualTo(1);
		assertThat(db.count("price_proposal_batches")).isEqualTo(1);
		assertThat(db.count("price_proposal_lines")).isEqualTo(4);
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM inventory_lines WHERE actual_closing_quantity IS NULL
				""", Integer.class)).isZero();
		var orders = db.jdbc.queryForList("SELECT channel, created_by_id FROM orders ORDER BY code");
		assertThat(orders).hasSize(2).allSatisfy(row -> {
			assertThat(row.get("channel")).isEqualTo("ON_BEHALF");
			assertThat(row.get("created_by_id")).isEqualTo(UUID.fromString("8c1e3a56-27d4-4b90-a681-5ef932dc074b"));
		});
		assertThat(db.jdbc.queryForObject("SELECT count(*) FROM accounts WHERE customer_id = ?", Integer.class,
				foodCost.customer().id())).isZero();
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM inventory_lines l JOIN inventory_periods p ON p.id = l.period_id
				WHERE p.month = '2026-09-01' AND l.actual_closing_quantity <> 0
				""", Integer.class)).isEqualTo(1);
		var omittedSalt = db.jdbc.queryForMap("""
				SELECT l.actual_closing_quantity, l.closing_value, l.consumption_cost
				FROM inventory_lines l JOIN inventory_periods p ON p.id = l.period_id
				WHERE p.month = '2026-09-01' AND l.ingredient_id = ?
				""", CatalogSeedIds.id("ingredient", "salt"));
		assertThat((java.math.BigDecimal) omittedSalt.get("actual_closing_quantity")).isEqualByComparingTo("0");
		assertThat((java.math.BigDecimal) omittedSalt.get("closing_value")).isEqualByComparingTo("0");
		assertThat((java.math.BigDecimal) omittedSalt.get("consumption_cost")).isEqualByComparingTo("0");

		assertPeriod("2026-09", null, 0, 0);
		assertPeriod("2026-10", new java.math.BigDecimal("0.35"), 20000000, 7000000);
		assertPeriod("2026-11", new java.math.BigDecimal("0.09"), 24000000, 2160000);

		var chicken = db.jdbc.queryForMap("""
				SELECT l.* FROM inventory_lines l JOIN inventory_periods p ON p.id = l.period_id
				JOIN ingredients i ON i.id = l.ingredient_id
				WHERE p.month = '2026-11-01' AND i.id = ?
				""", CatalogSeedIds.id("ingredient", "chicken"));
		assertThat((java.math.BigDecimal) chicken.get("opening_quantity")).isEqualByComparingTo("10000");
		assertThat((java.math.BigDecimal) chicken.get("opening_value")).isEqualByComparingTo("600000");
		assertThat((java.math.BigDecimal) chicken.get("purchased_quantity")).isEqualByComparingTo("30000");
		assertThat((java.math.BigDecimal) chicken.get("purchased_value")).isEqualByComparingTo("2100000");
		assertThat((java.math.BigDecimal) chicken.get("actual_closing_quantity")).isEqualByComparingTo("8000");
		assertThat((java.math.BigDecimal) chicken.get("average_unit_price")).isEqualByComparingTo("67.5");
		assertThat((java.math.BigDecimal) chicken.get("closing_value")).isEqualByComparingTo("540000");
		assertThat((java.math.BigDecimal) chicken.get("consumption_cost")).isEqualByComparingTo("2160000");

		assertThat(db.jdbc.queryForMap(
				"""
						SELECT a.target_food_cost, a.source_close_key, p.close_idempotency_key, p.actual_food_cost,
						  (p.status IS DISTINCT FROM 'CLOSED' OR p.close_idempotency_key IS DISTINCT FROM a.source_close_key)
						  AS source_outdated, s.target_food_cost AS settings_target, s.effective_at = a.effective_at AS same_time
						FROM target_food_cost_acceptances a JOIN inventory_periods p ON p.id = a.source_period_id
						JOIN business_settings s ON s.id = a.settings_id
						"""))
				.containsEntry("source_outdated", false).containsEntry("same_time", true)
				.containsEntry("settings_target", new java.math.BigDecimal("0.35000000"))
				.containsEntry("target_food_cost", new java.math.BigDecimal("0.35000000"))
				.containsEntry("actual_food_cost", new java.math.BigDecimal("0.35000000"));

		assertThat(db.jdbc.queryForMap("""
				SELECT status, processed_count, total_count FROM (
				  SELECT b.status, count(l.status) FILTER (WHERE l.status IS NOT NULL) processed_count,
				    count(l) total_count
				  FROM price_proposal_batches b JOIN price_proposal_lines l ON l.batch_id = b.id
				  WHERE b.month = '2026-12-01' GROUP BY b.status
				) proposal
				""")).containsEntry("status", "OPEN").containsEntry("processed_count", 3L).containsEntry("total_count",
				4L);
		assertThat(db.jdbc.queryForObject("""
				SELECT current_price FROM ingredients WHERE id = ?
				""", java.math.BigDecimal.class, CatalogSeedIds.id("ingredient", "white-rice")))
				.isEqualByComparingTo("25");

		var before = snapshot();
		db.jdbc.update("UPDATE customers SET name = 'Edited demo customer'");
		db.jdbc.update("UPDATE ingredients SET current_price = 999 WHERE id = ?",
				CatalogSeedIds.id("ingredient", "chicken"));
		var edited = snapshot();
		assertThat(edited).isNotEqualTo(before);
		var retry = db.applier().apply(catalog, operations, foodCost);
		assertThat(retry.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(retry.operations()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(retry.foodCost()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(snapshot()).isEqualTo(edited);
	}


	@Test
	void existingCatalogAndOperationsReceiveOnlyFoodCostWithoutChangingCatalogOrOperations() {
		seedCatalogAndOperationsOnly();
		db.jdbc.update("UPDATE dishes SET name = 'Manager dish' WHERE id = ?",
				CatalogSeedIds.id("dish", catalog.dishes().getFirst().key()));
		db.jdbc.update("UPDATE services SET name = 'Manager service'");
		var beforeDishes = db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id");
		var beforeServices = db.jdbc.queryForList("SELECT * FROM services ORDER BY id");
		var result = db.applier().apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id")).isEqualTo(beforeDishes);
		assertThat(db.jdbc.queryForList("SELECT * FROM services ORDER BY id")).isEqualTo(beforeServices);
		assertThat(db.count("catalog_seed_runs")).isEqualTo(3);
		db.assertCatalogCounts(catalog);
	}


	@ParameterizedTest
	@ValueSource(strings = {"customer", "order-code", "meal", "purchase", "period", "earlier-period", "later-period",
			"setting", "acceptance", "proposal", "extra-ingredient", "changed-price"})
	void userDataConflictsFailClosedWithoutFoodCostWrites(String conflict) {
		seedCatalogAndOperationsOnly();
		insertConflict(conflict);
		var before = snapshot();
		assertThatThrownBy(() -> db.applier().apply(catalog, operations, foodCost))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, error -> assertThat(error.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_FOOD_COST_CONFLICT));
		assertThat(snapshot()).isEqualTo(before);
		assertThat(db.jdbc.queryForObject("SELECT count(*) FROM catalog_seed_runs WHERE family = 'food-cost'",
				Integer.class)).isZero();
	}


	@Test
	void failureAfterFoodCostWritesRollsBackFoodCostRowsAndMarker() {
		seedCatalogAndOperationsOnly();
		db.jdbc.execute("""
				CREATE FUNCTION reject_food_cost_proposal_line() RETURNS trigger LANGUAGE plpgsql AS $$
				BEGIN RAISE EXCEPTION 'test food cost failure'; END; $$
				""");
		db.jdbc.execute("""
				CREATE TRIGGER reject_food_cost_proposal_line BEFORE INSERT ON price_proposal_lines
				FOR EACH ROW EXECUTE FUNCTION reject_food_cost_proposal_line()
				""");
		var before = snapshot();
		assertThatThrownBy(() -> db.applier().apply(catalog, operations, foodCost))
				.isInstanceOf(DataAccessException.class);
		assertThat(snapshot()).isEqualTo(before);
		assertThat(db.jdbc.queryForObject("SELECT count(*) FROM catalog_seed_runs WHERE family = 'food-cost'",
				Integer.class)).isZero();
	}


	private void assertPeriod(String month, java.math.BigDecimal actual, long revenue, long consumption) {
		var row = db.jdbc.queryForMap("""
				SELECT status, dish_revenue, consumption_cost, actual_food_cost, ingredient_profit
				FROM inventory_periods WHERE month = ?::date
				""", month + "-01");
		assertThat(row.get("status")).isEqualTo("CLOSED");
		assertThat(((java.math.BigDecimal) row.get("dish_revenue")).longValue()).isEqualTo(revenue);
		assertThat(((java.math.BigDecimal) row.get("consumption_cost")).longValue()).isEqualTo(consumption);
		if (actual == null) {
			assertThat(row.get("actual_food_cost")).isNull();
		} else {
			assertThat((java.math.BigDecimal) row.get("actual_food_cost")).isEqualByComparingTo(actual);
		}
		assertThat(((java.math.BigDecimal) row.get("ingredient_profit")).longValue()).isEqualTo(revenue - consumption);
	}


	private void seedCatalogAndOperationsOnly() {
		var store = new CatalogSeedStore(db.jdbc);
		new TransactionTemplate(new JdbcTransactionManager(db.dataSource)).executeWithoutResult(status -> {
			store.lockGuard();
			store.lockCatalog();
			store.lockOperations();
			store.assertNoCollisions(catalog);
			store.assertNoCollisions(operations);
			store.insertCatalog(catalog);
			store.insertRun(catalog);
			store.insertOperations(operations);
			store.insertOperationsRun(operations);
		});
	}


	private void insertConflict(String conflict) {
		switch (conflict) {
			case "customer" ->
				db.jdbc.update("INSERT INTO customers (id, name, phone) VALUES (?, 'Existing demo customer', ?)",
						UUID.randomUUID(), foodCost.customer().phone());
			case "order-code" -> {
				var customerId = UUID.randomUUID();
				db.jdbc.update("INSERT INTO customers (id, name, phone) VALUES (?, 'Unrelated', '0900000197')",
						customerId);
				db.jdbc.update("""
						INSERT INTO orders (id, code, customer_id, created_by_id, channel, status, created_at)
						VALUES (?, ?, ?, ?, 'ONLINE', 'PENDING', now())
						""", UUID.randomUUID(), foodCost.orders().getFirst().code(), customerId,
						foodCost.orders().getFirst().createdById());
			}
			case "meal" -> {
				var customerId = UUID.randomUUID();
				db.jdbc.update("INSERT INTO customers (id, name, phone) VALUES (?, 'Unrelated', '0900000198')",
						customerId);
				var orderId = UUID.randomUUID();
				db.jdbc.update("""
						INSERT INTO orders (id, code, customer_id, created_by_id, channel, status, created_at)
						VALUES (?, 'UNRELATED-ORDER', ?, ?, 'ONLINE', 'ACCEPTED', now())
						""", orderId, customerId, foodCost.orders().getFirst().createdById());
				db.jdbc.update("""
						INSERT INTO meals (id, order_id, event_type, address, starts_at, ends_at,
						original_serving_tables, serving_tables, setup_tables, setup_chairs, status)
						VALUES (?, ?, 'Other meal', 'Hà Nội', '2026-10-20T11:00:00+07:00',
						'2026-10-20T15:00:00+07:00', 1, 1, 1, 10, 'PLANNED')
						""", UUID.randomUUID(), orderId);
			}
			case "purchase" -> db.jdbc.update("""
					INSERT INTO ingredient_purchases (id, code, entered_at, supplier_name, entered_by_id)
					VALUES (?, 'PN-202611-0099', '2026-11-10T09:00:00+07:00', 'Existing purchase', ?)
					""", UUID.randomUUID(), foodCost.purchases().getLast().enteredById());
			case "period" ->
				db.jdbc.update("INSERT INTO inventory_periods (id, month) VALUES (?, '2026-09-01')", UUID.randomUUID());
			case "earlier-period" ->
				db.jdbc.update("INSERT INTO inventory_periods (id, month) VALUES (?, '2026-08-01')", UUID.randomUUID());
			case "later-period" ->
				db.jdbc.update("INSERT INTO inventory_periods (id, month) VALUES (?, '2027-01-01')", UUID.randomUUID());
			case "setting" -> insertSettings(UUID.randomUUID(), "0.42");
			case "acceptance" -> {
				insertSettings(UUID.randomUUID(), "0.42");
				var settingsId = db.jdbc.queryForObject("SELECT id FROM business_settings LIMIT 1", UUID.class);
				var periodId = UUID.randomUUID();
				db.jdbc.update("""
						INSERT INTO inventory_periods (id, month, status, dish_revenue, consumption_cost,
						actual_food_cost, ingredient_profit, counted_by_id, counted_at, closed_by_id, closed_at,
						close_idempotency_key) VALUES (?, '2026-12-01', 'CLOSED', 100, 10, 0.1, 90, ?,
						now(), ?, now(), ?)
						""", periodId, foodCost.periods().getLast().closedById(),
						foodCost.periods().getLast().closedById(), UUID.randomUUID());
				db.jdbc.update("""
						INSERT INTO target_food_cost_acceptances (id, source_period_id, source_month,
						source_close_key, target_food_cost, settings_id, effective_at, accepted_by_id, request_key)
						VALUES (?, ?, '2026-12-01', ?, 0.1, ?, now(), ?, ?)
						""", UUID.randomUUID(), periodId,
						db.jdbc.queryForObject("SELECT close_idempotency_key FROM inventory_periods WHERE id = ?",
								UUID.class, periodId),
						settingsId, foodCost.acceptance().acceptedById(), UUID.randomUUID());
			}
			case "proposal" -> db.jdbc.update("""
					INSERT INTO price_proposal_batches (id, month, calculation_at, from_date, to_date, created_at,
					source, status) VALUES (?, '2026-12-01', now(), now() - interval '30 days', now(), now(),
					'SCHEDULED', 'COMPLETED')
					""", UUID.randomUUID());
			case "extra-ingredient" -> db.jdbc.update("""
					INSERT INTO ingredients (id, name, standard_unit, current_price, active)
					VALUES (?, 'Manager extra ingredient', 'g', 10, true)
					""", UUID.randomUUID());
			case "changed-price" -> db.jdbc.update("UPDATE ingredients SET current_price = 999 WHERE id = ?",
					CatalogSeedIds.id("ingredient", "chicken"));
			default -> throw new AssertionError(conflict);
		}
	}


	private void insertSettings(UUID id, String target) {
		db.jdbc.update("""
				INSERT INTO business_settings (
					id, target_food_cost, tax_rate, recommended_dish_count, minimum_deposit_rate,
					maximum_deposit_rate, default_equipment_reserve_rate, quotation_validity_days,
					temporary_hold_hours, qr_validity_minutes, minimum_advance_booking_days,
					maximum_advance_booking_days, minimum_serving_tables, dish_change_deadline_days,
					table_change_deadline_days, maximum_table_reduction_rate, free_delivery_radius_km,
					delivery_fee_per_km, reference_radius_km, staff_arrival_before_hours,
					equipment_cleaning_buffer_hours, maximum_working_hours_per_day,
					minimum_rest_hours_between_shifts, setup_tables_per_server, serving_tables_per_cook,
					minimum_cooks, drivers_per_ten_tables, compensation_exempt_loss_rate,
					money_rounding_unit, maximum_failed_login_attempts, effective_at, updated_by_id)
				VALUES (?, ?, 0, 6, 0.5, 1, 0.1, 7, 24, 15, 3, 90, 1, 5, 3, 0.15, 10, 15000, 20,
					3, 12, 12, 8, 3, 5, 2, 2, 0.01, 500, 5, now(), ?)
				""", id, new java.math.BigDecimal(target), foodCost.settings().updatedById());
		db.jdbc.update("INSERT INTO deposit_refund_tiers VALUES (?, 0, 0), (?, 30, 1)", id, id);
	}


	private Object snapshot() {
		return List.of(db.jdbc.queryForList("SELECT * FROM dish_categories ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM ingredients ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM recipe_lines ORDER BY dish_id, ingredient_id"),
				db.jdbc.queryForList("SELECT * FROM equipment_types ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM staff ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM services ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM catalog_seed_runs ORDER BY family"),
				db.jdbc.queryForList("SELECT id, phone, status, staff_id, customer_id FROM accounts ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM account_roles ORDER BY account_id, role_id"),
				db.jdbc.queryForList("SELECT * FROM customers ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM orders ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM meals ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM meal_dishes ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM meal_prices ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM ingredient_purchases ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM ingredient_purchase_lines ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM inventory_periods ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM inventory_lines ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM business_settings ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM deposit_refund_tiers ORDER BY settings_id, minimum_days"),
				db.jdbc.queryForList("SELECT * FROM target_food_cost_acceptances ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM price_proposal_batches ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM price_proposal_lines ORDER BY id"));
	}
}
