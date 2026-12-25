package mastercookvn.mastercookvn.catalog.seed;

import static mastercookvn.mastercookvn.catalog.seed.CatalogSeedIds.id;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataAccessException;

class CatalogSeedApplierIT {
	private CatalogSeedTestDatabase db;

	private final ValidatedCatalogSeed seed = new CatalogSeedLoader().load();

	private final OperationsSeed operations = new CatalogSeedLoader().loadOperations();

	private final FoodCostSeed foodCost = new CatalogSeedLoader().loadFoodCost(seed);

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
	void appliesValidatedDatasetAndRelationships() {
		db.jdbc.update("""
				INSERT INTO services (id, name, unit, unit_price, active)
				VALUES (?, 'Unrelated manager service', 'piece', 500, true)
				""", UUID.randomUUID());
		var unrelated = db.unrelatedCounts();
		var result = db.applier().apply(seed, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		db.assertCatalogCounts(seed);
		for (var category : seed.categories()) {
			assertThat(
					db.jdbc.queryForMap("SELECT * FROM dish_categories WHERE id = ?", id("category", category.key())))
					.containsEntry("name", category.name()).containsEntry("sort_order", category.sortOrder())
					.containsEntry("active", category.active()).containsEntry("version", 0L);
		}
		for (var ingredient : seed.ingredients()) {
			var row = db.jdbc.queryForMap("SELECT * FROM ingredients WHERE id = ?", id("ingredient", ingredient.key()));
			var line = foodCost.proposal().lines().stream()
					.filter(value -> value.ingredientId().equals(id("ingredient", ingredient.key()))).findFirst();
			var selected = line.filter(value -> value.selectedPrice() != null);
			assertThat(row).containsEntry("name", ingredient.name())
					.containsEntry("standard_unit", ingredient.standardUnit())
					.containsEntry("active", ingredient.active())
					.containsEntry("version", selected.isPresent() ? 1L : 0L);
			assertThat((BigDecimal) row.get("current_price")).isEqualByComparingTo(
					selected.map(FoodCostSeed.ProposalLine::selectedPrice).orElse(ingredient.currentPrice()));
		}
		for (var dish : seed.dishes()) {
			var row = db.jdbc.queryForMap("SELECT * FROM dishes WHERE id = ?", id("dish", dish.key()));
			assertThat(row).containsEntry("name", dish.name()).containsEntry("description", dish.description())
					.containsEntry("category_id", id("category", dish.categoryKey())).containsEntry("image_id", null)
					.containsEntry("external_image_url", dish.externalImageUrl())
					.containsEntry("available", dish.available()).containsEntry("version", 0L);
			assertThat((BigDecimal) row.get("standard_price")).isEqualByComparingTo(dish.standardPrice());
			for (var recipe : dish.recipe()) {
				assertThat(db.jdbc.queryForObject("""
						SELECT standard_quantity FROM recipe_lines WHERE dish_id = ? AND ingredient_id = ?
						""", BigDecimal.class, id("dish", dish.key()), id("ingredient", recipe.ingredientKey())))
						.isEqualByComparingTo(recipe.standardQuantity());
			}
		}
		var marker = db.jdbc.queryForMap("SELECT * FROM catalog_seed_runs WHERE family = ?", seed.family());
		assertThat(marker).containsEntry("version", seed.version()).containsEntry("checksum", seed.checksum())
				.containsEntry("category_count", seed.counts().categories())
				.containsEntry("ingredient_count", seed.counts().ingredients())
				.containsEntry("dish_count", seed.counts().dishes())
				.containsEntry("recipe_line_count", seed.counts().recipeLines());
		assertThat(marker.get("applied_at")).isNotNull();
		var after = db.unrelatedCounts();
		for (var table : java.util.List.of("equipment_types", "staff", "services", "customers", "orders", "meals",
				"meal_dishes", "meal_prices", "ingredient_purchases", "ingredient_purchase_lines", "inventory_periods",
				"inventory_lines", "business_settings", "deposit_refund_tiers", "target_food_cost_acceptances",
				"price_proposal_batches", "price_proposal_lines")) {
			unrelated.remove(table);
			after.remove(table);
		}
		assertThat(after).isEqualTo(unrelated);
	}


	@Test
	void sameReleaseIsNoOpAndPreservesManagerChanges() {
		db.applier().apply(seed, operations, foodCost);
		db.jdbc.update("UPDATE dishes SET name = 'Manager dish', standard_price = 123456, version = 4 WHERE id = ?",
				id("dish", seed.dishes().getFirst().key()));
		db.jdbc.update(
				"UPDATE ingredients SET name = 'Manager ingredient', current_price = 321, version = 7 WHERE id = ?",
				id("ingredient", seed.ingredients().getFirst().key()));
		db.jdbc.update("UPDATE dish_categories SET name = 'Manager category', active = false, version = 2 WHERE id = ?",
				id("category", seed.categories().getFirst().key()));
		var before = snapshot();
		assertThat(db.applier().apply(seed, operations, foodCost).catalog())
				.isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(snapshot()).isEqualTo(before);
		db.assertCatalogCounts(seed);
	}


	@Test
	void sameVersionDifferentChecksumFails() throws Exception {
		db.applier().apply(seed, operations, foodCost);
		var data = CatalogSeedLoaderTest.changed("provenance.json", root -> CatalogSeedLoaderTest
				.first(root, "ingredientDecisions").put("rationale", "Alternate reviewed sample rationale"));
		var alternate = CatalogSeedLoaderTest.loader(data).load();
		assertThat(alternate.checksum()).isNotEqualTo(seed.checksum());
		var before = snapshot();
		assertConflict(alternate, CatalogSeedConflictException.Reason.CHECKSUM_CONFLICT);
		assertThat(snapshot()).isEqualTo(before);
	}


	@Test
	void newVersionFailsWithoutUpgrade() {
		new CatalogSeedStore(db.jdbc).insertRun(seed);
		db.jdbc.update("UPDATE catalog_seed_runs SET version = 'v0'");
		var before = snapshot();
		assertConflict(seed, CatalogSeedConflictException.Reason.UPGRADE_UNSUPPORTED);
		assertThat(snapshot()).isEqualTo(before);
		assertThat(db.count("dishes")).isZero();
	}


	@ParameterizedTest
	@CsvSource({"category,id", "ingredient,id", "dish,id", "category,name", "ingredient,name", "dish,name"})
	void preexistingIdOrCanonicalNameFailsWithoutAdoption(String type, String collision) {
		String key = switch (type) {
			case "category" -> seed.categories().getFirst().key();
			case "ingredient" -> seed.ingredients().getFirst().key();
			default -> seed.dishes().getFirst().key();
		};
		String name = switch (type) {
			case "category" -> seed.categories().getFirst().name();
			case "ingredient" -> seed.ingredients().getFirst().name();
			default -> seed.dishes().getFirst().name();
		};
		UUID target = collision.equals("id") ? id(type, key) : UUID.randomUUID();
		String stored = collision.equals("id")
				? "Unrelated orphan manager record"
				: " \u00a0" + Normalizer.normalize(name.toUpperCase(Locale.ROOT), Normalizer.Form.NFD).replace(" ",
						"\u00a0 \u001c\t") + "\t ";
		switch (type) {
			case "category" ->
				db.jdbc.update("INSERT INTO dish_categories (id, name, sort_order, active) VALUES (?, ?, 42, false)",
						target, stored);
			case "ingredient" -> db.jdbc.update(
					"INSERT INTO ingredients (id, name, standard_unit, current_price, active) VALUES (?, ?, 'g', 12, false)",
					target, stored);
			default -> {
				UUID category = UUID.randomUUID();
				db.jdbc.update(
						"INSERT INTO dish_categories (id, name, sort_order, active) VALUES (?, 'Sentinel', 42, true)",
						category);
				db.jdbc.update(
						"INSERT INTO dishes (id, category_id, name, standard_price, available) VALUES (?, ?, ?, 500, false)",
						target, category, stored);
			}
		}
		var before = snapshot();
		assertConflict(seed, CatalogSeedConflictException.Reason.EXISTING_CATALOG_CONFLICT);
		assertThat(snapshot()).isEqualTo(before);
	}


	@Test
	void failedRecipeInsertRollsBackEntireApplication() {
		UUID sentinel = UUID.randomUUID();
		db.jdbc.update(
				"INSERT INTO ingredients (id, name, standard_unit, current_price, active) VALUES (?, 'Sentinel', 'g', 7, false)",
				sentinel);
		var before = snapshot();
		db.jdbc.execute("""
				CREATE FUNCTION reject_late_recipe() RETURNS trigger LANGUAGE plpgsql AS $$
				BEGIN
					IF (SELECT count(*) FROM recipe_lines) >= %d THEN
						RAISE EXCEPTION 'Test-owned late recipe failure';
					END IF;
					RETURN NEW;
				END; $$
				""".formatted(seed.counts().recipeLines() - 1));
		db.jdbc.execute(
				"CREATE TRIGGER reject_late_recipe BEFORE INSERT ON recipe_lines FOR EACH ROW EXECUTE FUNCTION reject_late_recipe()");
		assertThatThrownBy(() -> db.applier().apply(seed, operations, foodCost)).isInstanceOf(DataAccessException.class)
				.satisfies(error -> {
					Throwable root = error;
					while (root.getCause() != null) {
						root = root.getCause();
					}
					assertThat(root).isInstanceOf(SQLException.class);
					assertThat(((SQLException) root).getSQLState()).isEqualTo("P0001");
					assertThat(root).hasMessageContaining("Test-owned late recipe failure");
				});
		assertThat(snapshot()).isEqualTo(before);
		assertThat(db.count("catalog_seed_runs")).isZero();
	}


	@Test
	void selectionAppliesOnlySelectedMissingBaseDatasets() {
		var result = db.applier().apply(seed, operations, foodCost, CatalogSeedSelection.parse("operations"));
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.SKIPPED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.SKIPPED);
		assertThat(db.count("dish_categories")).isZero();
		assertThat(db.count("equipment_types")).isEqualTo(operations.equipment().size());
		assertThat(db.count("catalog_seed_runs")).isEqualTo(1);
		assertThat(db.jdbc.queryForMap("SELECT version, checksum FROM catalog_seed_runs WHERE family = 'operations'"))
				.containsEntry("version", operations.version()).containsEntry("checksum", operations.checksum());
	}


	@Test
	void selectedFoodCostRequiresCatalogDependency() {
		var before = snapshot();
		assertThatThrownBy(() -> db.applier().apply(seed, operations, foodCost, CatalogSeedSelection.parse("foodCost")))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, conflict -> assertThat(conflict.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.MISSING_DEPENDENCY));
		assertThat(snapshot()).isEqualTo(before);
	}


	@Test
	void selectedShowcaseRequiresBaseDependenciesBeforeAnyWrite() {
		var before = snapshot();
		assertThatThrownBy(
				() -> db.applier().apply(seed, operations, foodCost, CatalogSeedSelection.parse("catalog,showcase")))
				.isInstanceOfSatisfying(CatalogSeedConflictException.class, conflict -> assertThat(conflict.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.MISSING_DEPENDENCY));
		assertThat(snapshot()).isEqualTo(before);
		assertThat(db.count("catalog_seed_runs")).isZero();
	}


	@Test
	void missingGuardFailsClosed() {
		db.jdbc.update("DELETE FROM catalog_seed_guard");
		assertThatThrownBy(() -> db.applier().apply(seed, operations, foodCost))
				.isInstanceOf(IllegalStateException.class);
		db.assertEmptyCatalog();
	}


	private Object snapshot() {
		return java.util.List.of(db.jdbc.queryForList("SELECT * FROM dish_categories ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM ingredients ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM dishes ORDER BY id"),
				db.jdbc.queryForList("SELECT * FROM recipe_lines ORDER BY dish_id, ingredient_id"),
				db.jdbc.queryForList("SELECT * FROM catalog_seed_runs ORDER BY family"),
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


	private void assertConflict(ValidatedCatalogSeed input, CatalogSeedConflictException.Reason reason) {
		assertThatThrownBy(() -> db.applier().apply(input, operations, foodCost)).isInstanceOfSatisfying(
				CatalogSeedConflictException.class, failure -> assertThat(failure.reason()).isEqualTo(reason));
	}
}
