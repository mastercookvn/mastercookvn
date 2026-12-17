package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class CatalogSeedSchemaIT {
	@Test
	void upgradesV11WithoutChangingExistingDataOrSeedingDemoCatalog() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate("11");
			UUID sentinel = UUID.randomUUID();
			db.jdbc.update(
					"INSERT INTO dish_categories (id, name, sort_order, active) VALUES (?, 'Manager category', 77, false)",
					sentinel);
			var unrelated = db.unrelatedCounts();
			db.migrate("12");
			assertThat(db.count("dish_categories")).isEqualTo(1);
			assertThat(db.jdbc.queryForMap("SELECT * FROM dish_categories WHERE id = ?", sentinel))
					.containsEntry("name", "Manager category").containsEntry("sort_order", 77)
					.containsEntry("active", false).containsEntry("version", 0L);
			assertThat(db.unrelatedCounts()).isEqualTo(unrelated);
			assertTechnicalTables(db);
			for (var table : java.util.List.of("ingredients", "dishes", "recipe_lines")) {
				assertThat(db.count(table)).isZero();
			}
		}
	}


	@Test
	void freshMigrationCreatesOnlyTechnicalSingletonAndEnforcesMarkerConstraints() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.assertEmptyCatalog();
			assertTechnicalTables(db);
			assertThatThrownBy(() -> db.jdbc.update("INSERT INTO catalog_seed_guard VALUES (2)"))
					.isInstanceOf(DataIntegrityViolationException.class);
			assertThatThrownBy(() -> db.jdbc.update("INSERT INTO catalog_seed_guard VALUES (1)"))
					.isInstanceOf(DataIntegrityViolationException.class);
			var seed = new CatalogSeedLoader().load();
			new CatalogSeedStore(db.jdbc).insertRun(seed);
			assertThatThrownBy(() -> new CatalogSeedStore(db.jdbc).insertRun(seed))
					.isInstanceOf(DataIntegrityViolationException.class);
			for (var column : java.util.List.of("version", "checksum", "applied_at", "category_count",
					"ingredient_count", "dish_count", "recipe_line_count")) {
				assertThatThrownBy(() -> db.jdbc.update("UPDATE catalog_seed_runs SET " + column + " = NULL"))
						.isInstanceOf(DataIntegrityViolationException.class);
			}
			for (var column : java.util.List.of("category_count", "ingredient_count", "dish_count",
					"recipe_line_count")) {
				assertThatThrownBy(() -> db.jdbc.update("UPDATE catalog_seed_runs SET " + column + " = -1"))
						.isInstanceOf(DataIntegrityViolationException.class);
			}
			for (var invalid : java.util.List.of("", "A".repeat(64), "g".repeat(64), "a".repeat(63), "a".repeat(65))) {
				assertThatThrownBy(() -> db.jdbc.update("UPDATE catalog_seed_runs SET checksum = ?", invalid))
						.isInstanceOf(DataIntegrityViolationException.class);
			}
		}
	}


	private void assertTechnicalTables(CatalogSeedTestDatabase db) {
		assertThat(db.jdbc.queryForList("SELECT id FROM catalog_seed_guard", Integer.class)).containsExactly(1);
		assertThat(db.count("catalog_seed_runs")).isZero();
	}
}
