package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class OperationsSeedApplierIT {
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
	void freshApplyPersistsBothMarkersAndOperationsAndRetryPreservesEdits() {
		var result = db.applier().apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		db.assertCatalogCounts(catalog);
		assertThat(db.count("equipment_types")).isEqualTo(operations.equipment().size());
		assertThat(db.count("staff")).isEqualTo(operations.staff().size());
		assertThat(db.count("services")).isEqualTo(operations.services().size());
		for (var item : operations.equipment()) {
			assertThat(db.jdbc.queryForMap(
					"SELECT name, unit, basis, owned, ready, in_use, damaged, active FROM equipment_types WHERE id = ?",
					item.id())).containsEntry("name", item.name()).containsEntry("unit", item.unit())
					.containsEntry("basis", item.basis().name()).containsEntry("owned", item.owned())
					.containsEntry("ready", item.ready()).containsEntry("in_use", item.inUse())
					.containsEntry("damaged", item.damaged()).containsEntry("active", item.active());
		}
		for (var person : operations.staff()) {
			assertThat(db.jdbc.queryForMap("SELECT name, phone, type, position, status FROM staff WHERE id = ?",
					person.id())).containsEntry("name", person.name()).containsEntry("phone", person.phone())
					.containsEntry("type", person.type().name()).containsEntry("position", person.position().name())
					.containsEntry("status", person.status());
		}
		assertThat(db.jdbc.queryForObject("SELECT count(*) FROM accounts WHERE staff_id IS NOT NULL", Integer.class))
				.isZero();
		for (var service : operations.services()) {
			assertThat(db.jdbc.queryForMap(
					"SELECT name, description, unit, unit_price, active FROM services WHERE id = ?", service.id()))
					.containsEntry("name", service.name()).containsEntry("description", service.description())
					.containsEntry("unit", service.unit()).containsEntry("unit_price", service.unitPrice())
					.containsEntry("active", service.active());
		}
		assertThat(db.jdbc.queryForMap("SELECT version, checksum FROM catalog_seed_runs WHERE family = 'operations'"))
				.containsEntry("version", operations.version()).containsEntry("checksum", operations.checksum());
		db.jdbc.update("UPDATE equipment_types SET name = 'Edited equipment' WHERE id = ?",
				operations.equipment().getFirst().id());
		db.jdbc.update("UPDATE staff SET name = 'Edited staff' WHERE id = ?", operations.staff().getFirst().id());
		db.jdbc.update("UPDATE services SET name = 'Edited service' WHERE id = ?",
				operations.services().getFirst().id());
		var before = snapshot();
		result = db.applier().apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(snapshot()).isEqualTo(before);
	}


	@Test
	void existingCatalogUsesActualMarkerAndAddsOnlyOperations() {
		var store = new CatalogSeedStore(db.jdbc);
		new TransactionTemplate(new JdbcTransactionManager(db.dataSource)).executeWithoutResult(status -> {
			store.lockGuard();
			store.lockCatalog();
			store.insertCatalog(catalog);
			store.insertRun(catalog);
		});
		db.jdbc.update("UPDATE dishes SET name = 'Manager edit' WHERE id = ?",
				CatalogSeedIds.id("dish", catalog.dishes().getFirst().key()));
		var beforeDishes = db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id");
		var beforeMarker = db.jdbc.queryForMap("SELECT * FROM catalog_seed_runs WHERE family = ?", catalog.family());
		assertThat(beforeMarker).containsEntry("version", catalog.version()).containsEntry("checksum",
				catalog.checksum());
		var result = db.applier().apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id")).isEqualTo(beforeDishes);
		assertThat(db.jdbc.queryForMap("SELECT * FROM catalog_seed_runs WHERE family = ?", catalog.family()))
				.isEqualTo(beforeMarker);
		db.assertCatalogCounts(catalog);
	}


	@ParameterizedTest
	@ValueSource(strings = {"missing", "locked", "phone", "role"})
	void invalidAccountFailsBeforeAnySeedWrites(String failure) {
		var id = UUID.fromString("4a923c71-b658-4e8d-9f20-167a8c3d502e");
		switch (failure) {
			case "missing" -> {
				db.jdbc.update("DELETE FROM account_roles WHERE account_id = ?", id);
				db.jdbc.update("DELETE FROM accounts WHERE id = ?", id);
			}
			case "locked" -> db.jdbc.update("UPDATE accounts SET status = 'LOCKED' WHERE id = ?", id);
			case "phone" -> db.jdbc.update("UPDATE accounts SET phone = '0999999999' WHERE id = ?", id);
			case "role" -> db.jdbc.update("""
					UPDATE account_roles SET role_id = (SELECT id FROM roles WHERE code = 'CONSULTANT')
					WHERE account_id = ?
					""", id);
			default -> throw new AssertionError(failure);
		}
		var before = snapshot();
		assertConflict(CatalogSeedConflictException.Reason.ACCOUNT_PREFLIGHT_FAILED);
		assertThat(snapshot()).isEqualTo(before);
		db.assertEmptyCatalog();
	}


	@ParameterizedTest
	@CsvSource({"equipment,id", "equipment,name", "staff,id", "staff,name", "staff,phone", "service,id",
			"service,name"})
	void unmarkedOperationsCollisionsAreNeverAdopted(String type, String collision) {
		var equipment = operations.equipment().getFirst();
		var staff = operations.staff().getFirst();
		var service = operations.services().getFirst();
		switch (type) {
			case "equipment" -> db.jdbc.update("""
					INSERT INTO equipment_types (id, name, unit, basis, rate, reserve, minimum, compensation,
					owned, ready, in_use, damaged, active) VALUES (?, ?, 'piece', 'MEAL', 1, 0, 0, 0, 0, 0, 0, 0, true)
					""", collision.equals("id") ? equipment.id() : UUID.randomUUID(),
					collision.equals("name")
							? "  " + equipment.name().toUpperCase(java.util.Locale.ROOT) + "  "
							: "Other equipment");
			case "staff" -> db.jdbc.update(
					"""
							INSERT INTO staff (id, name, phone, type, position, status) VALUES (?, ?, ?, 'PERMANENT', 'COOK', 'ACTIVE')
							""",
					collision.equals("id") ? staff.id() : UUID.randomUUID(),
					collision.equals("name")
							? "  " + staff.name().toUpperCase(java.util.Locale.ROOT) + "  "
							: "Other staff",
					collision.equals("phone") ? staff.phone() : "0999999998");
			case "service" -> db.jdbc.update("""
					INSERT INTO services (id, name, unit, unit_price, active) VALUES (?, ?, 'piece', 1, true)
					""", collision.equals("id") ? service.id() : UUID.randomUUID(),
					collision.equals("name")
							? "  " + service.name().toUpperCase(java.util.Locale.ROOT) + "  "
							: "Other service");
			default -> throw new AssertionError(type);
		}
		var before = snapshot();
		assertConflict(CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT);
		assertThat(snapshot()).isEqualTo(before);
	}


	@Test
	void existingAccountWithStaffPhoneFailsWithoutWrites() {
		db.jdbc.update("""
				INSERT INTO accounts (id, phone, password_hash, display_name, status)
				VALUES (?, ?, 'test-only', 'Unrelated account', 'ACTIVE')
				""", UUID.randomUUID(), operations.staff().getFirst().phone());
		var before = snapshot();
		assertConflict(CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT);
		assertThat(snapshot()).isEqualTo(before);
		db.assertEmptyCatalog();
	}


	@ParameterizedTest
	@CsvSource({"catalog,version", "catalog,checksum", "operations,version", "operations,checksum", "food-cost,version",
			"food-cost,checksum"})
	void mismatchedMarkerFailsWithoutModifications(String family, String field) {
		db.applier().apply(catalog, operations, foodCost);
		String marker = family.equals("catalog")
				? catalog.family()
				: family.equals("operations") ? "operations" : "food-cost";
		db.jdbc.update("UPDATE catalog_seed_runs SET " + field + " = ? WHERE family = ?",
				field.equals("checksum") ? "0".repeat(64) : "other-version", marker);
		var before = snapshot();
		assertConflict(field.equals("checksum")
				? CatalogSeedConflictException.Reason.CHECKSUM_CONFLICT
				: CatalogSeedConflictException.Reason.UPGRADE_UNSUPPORTED);
		assertThat(snapshot()).isEqualTo(before);
	}


	@Test
	void failureAfterCatalogAndOperationsWritesRollsBackEverything() {
		db.jdbc.execute("""
				CREATE FUNCTION reject_seed_service() RETURNS trigger LANGUAGE plpgsql AS $$
				BEGIN RAISE EXCEPTION 'test seed failure'; END; $$
				""");
		db.jdbc.execute("""
				CREATE TRIGGER reject_seed_service BEFORE INSERT ON services
				FOR EACH ROW EXECUTE FUNCTION reject_seed_service()
				""");
		var before = snapshot();
		assertThatThrownBy(() -> db.applier().apply(catalog, operations, foodCost))
				.isInstanceOf(DataAccessException.class);
		assertThat(snapshot()).isEqualTo(before);
		db.assertEmptyCatalog();
	}


	private void assertConflict(CatalogSeedConflictException.Reason reason) {
		assertThatThrownBy(() -> db.applier().apply(catalog, operations, foodCost)).isInstanceOfSatisfying(
				CatalogSeedConflictException.class, failure -> assertThat(failure.reason()).isEqualTo(reason));
	}


	private List<?> snapshot() {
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
