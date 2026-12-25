package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ShowcaseSeedApplierIT {
	private final CatalogSeedLoader loader = new CatalogSeedLoader();

	private final ValidatedCatalogSeed catalog = loader.load();

	private final OperationsSeed operations = loader.loadOperations();

	private final ShowcaseSeed showcase = loader.loadShowcase(catalog, operations);

	private CatalogSeedTestDatabase db;

	@BeforeEach
	void open() throws Exception {
		db = new CatalogSeedTestDatabase();
		db.migrate(null);
		db.insertExpectedAccounts();
		db.applier().apply(catalog, operations, loader.loadFoodCost(catalog));
	}


	@AfterEach
	void close() {
		if (db != null) {
			db.close();
		}
	}


	@Test
	void addsMenuSetsCrewAndPendingOrdersOnTopOfTheReleasedDatasets() {
		var before = db.unrelatedCounts();
		assertThat(db.applier().applyShowcase(showcase)).isEqualTo(CatalogSeedResult.Status.APPLIED);

		assertThat(db.count("menu_sets")).isEqualTo(showcase.menuSets().size());
		assertThat(db.count("staff")).isEqualTo(before.get("staff") + showcase.operations().staff().size());
		assertThat(db.count("orders")).isEqualTo(before.get("orders") + showcase.orders().size());
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM meals JOIN orders ON orders.id = meals.order_id
				WHERE orders.status = 'PENDING' AND meals.status = 'PLANNED'
				""", Long.class)).isEqualTo(5);
		assertThat(db.count("contracts")).isZero();
	}


	@Test
	void pricesMatchTheSnapshotsOfDishesAndServices() {
		db.applier().applyShowcase(showcase);

		for (var order : showcase.orders()) {
			for (var meal : order.meals()) {
				var expected = db.jdbc.queryForObject("""
						SELECT (SELECT sum(standard_unit_price_snapshot) FROM meal_dishes WHERE meal_id = ?) * ?
						+ (SELECT coalesce(sum(quantity * unit_price_snapshot), 0) FROM meal_services WHERE meal_id = ?)
						""", BigDecimal.class, meal.id(), meal.servingTables(), meal.id());
				var total = db.jdbc.queryForObject("SELECT total FROM meal_prices WHERE meal_id = ?", BigDecimal.class,
						meal.id());
				assertThat(total.subtract(expected).abs()).isLessThanOrEqualTo(BigDecimal.valueOf(250));
				assertThat(total.remainder(BigDecimal.valueOf(500))).isEqualByComparingTo(BigDecimal.ZERO);
			}
		}
	}


	@Test
	void rerunLeavesEveryRowUnchanged() {
		db.applier().applyShowcase(showcase);
		db.jdbc.update("UPDATE menu_sets SET description = 'Quản lý đã sửa' WHERE id = ?",
				showcase.menuSets().getFirst().id());
		var before = db.unrelatedCounts();

		assertThat(db.applier().applyShowcase(showcase)).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(db.unrelatedCounts()).isEqualTo(before);
		assertThat(db.jdbc.queryForObject("SELECT description FROM menu_sets WHERE id = ?", String.class,
				showcase.menuSets().getFirst().id())).isEqualTo("Quản lý đã sửa");
	}


	@Test
	void existingMenuSetWithTheSameNameBlocksTheWholeShowcase() {
		db.jdbc.update("INSERT INTO menu_sets (id, name, available) VALUES (?, ?, true)", UUID.randomUUID(),
				showcase.menuSets().getLast().name());
		var before = db.unrelatedCounts();

		assertThatThrownBy(() -> db.applier().applyShowcase(showcase))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, conflict -> assertThat(conflict.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_SHOWCASE_CONFLICT));
		assertThat(db.unrelatedCounts()).isEqualTo(before);
	}


	@ParameterizedTest
	@ValueSource(strings = {"UPDATE dishes SET available = false WHERE id = ?",
			"UPDATE dish_categories SET active = false WHERE id = (SELECT category_id FROM dishes WHERE id = ?)"})
	void menuSetsAreRefusedOnceADishOrItsCategoryIsStopped(String stop) {
		db.jdbc.update(stop, showcase.menuSets().getFirst().dishIds().getFirst());
		var before = db.unrelatedCounts();

		assertThatThrownBy(() -> db.applier().applyShowcase(showcase))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, conflict -> assertThat(conflict.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_SHOWCASE_CONFLICT));
		assertThat(db.unrelatedCounts()).isEqualTo(before);
	}


	@Test
	void appliesShowcaseWhenEarlierCatalogMarkerChecksumDiffers() {
		db.jdbc.update("UPDATE catalog_seed_runs SET checksum = ? WHERE family = 'catalog'", "9e2e".repeat(16));
		var markerBefore = db.jdbc.queryForMap("SELECT * FROM catalog_seed_runs WHERE family = 'catalog'");
		var dishesBefore = db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id");

		assertThat(db.applier().applyShowcase(showcase)).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(db.jdbc.queryForMap("SELECT * FROM catalog_seed_runs WHERE family = 'catalog'"))
				.isEqualTo(markerBefore);
		assertThat(db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id")).isEqualTo(dishesBefore);
		assertThat(db.count("menu_sets")).isEqualTo(showcase.menuSets().size());
	}


	@Test
	void missingBaseDependencyFailsWithoutShowcaseWrites() {
		db.jdbc.update("DELETE FROM catalog_seed_runs WHERE family = 'operations'");
		var before = db.unrelatedCounts();

		assertThatThrownBy(() -> db.applier().applyShowcase(showcase))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, conflict -> assertThat(conflict.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.MISSING_DEPENDENCY));
		assertThat(db.unrelatedCounts()).isEqualTo(before);
		assertThat(db.count("menu_sets")).isZero();
	}


	@Test
	void changedChecksumIsRejected() {
		db.applier().applyShowcase(showcase);
		db.jdbc.update("UPDATE catalog_seed_runs SET checksum = ? WHERE family = 'showcase'", "0".repeat(64));

		assertThatThrownBy(() -> db.applier().applyShowcase(showcase))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, conflict -> assertThat(conflict.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.CHECKSUM_CONFLICT));
	}
}
