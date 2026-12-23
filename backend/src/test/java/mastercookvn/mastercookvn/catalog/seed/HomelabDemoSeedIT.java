package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;

class HomelabDemoSeedIT {
	private CatalogSeedTestDatabase db;

	private String script;

	@BeforeEach
	void open() throws Exception {
		db = new CatalogSeedTestDatabase();
		assertThat(db.jdbc.queryForObject("SHOW server_version_num", Integer.class)).isBetween(180000, 189999);
		db.migrate(null);
		script = new ClassPathResource("db/demo/demo-seed.sql").getContentAsString(StandardCharsets.UTF_8);
	}


	@AfterEach
	void close() {
		if (db != null) {
			db.close();
		}
	}


	@Test
	void repeatPreservesEditsAndDoesNotRecreateDeletedRecords() {
		db.jdbc.execute(script);
		assertThat(db.count("dish_categories")).isEqualTo(1);
		assertThat(db.count("ingredients")).isEqualTo(2);
		assertThat(db.count("dishes")).isEqualTo(1);
		assertThat(db.count("recipe_lines")).isEqualTo(2);
		assertThat(db.count("equipment_types")).isEqualTo(2);
		assertThat(db.count("inventory_periods")).isZero();
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM dish_categories
				WHERE id = 'd0000000-0000-4000-8000-000000000001'
				  AND name = 'Món mẫu' AND sort_order = 1 AND active
				""", Long.class)).isEqualTo(1);
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM ingredients
				WHERE (id = 'd0000000-0000-4000-8000-000000000011'
				       AND name = 'Gạo mẫu' AND standard_unit = 'g' AND current_price = 30 AND active)
				   OR (id = 'd0000000-0000-4000-8000-000000000012'
				       AND name = 'Nấm mẫu' AND standard_unit = 'g' AND current_price = 80 AND active)
				""", Long.class)).isEqualTo(2);
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM dishes
				WHERE id = 'd0000000-0000-4000-8000-000000000021'
				  AND category_id = 'd0000000-0000-4000-8000-000000000001'
				  AND name = 'Cơm nấm mẫu' AND description = 'Dữ liệu minh họa, không phải báo giá'
				  AND standard_price = 150000 AND available
				""", Long.class)).isEqualTo(1);
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM recipe_lines
				WHERE dish_id = 'd0000000-0000-4000-8000-000000000021'
				  AND ((ingredient_id = 'd0000000-0000-4000-8000-000000000011' AND standard_quantity = 1000)
				    OR (ingredient_id = 'd0000000-0000-4000-8000-000000000012' AND standard_quantity = 500))
				""", Long.class)).isEqualTo(2);
		assertThat(db.jdbc.queryForObject("""
				SELECT count(*) FROM equipment_types
				WHERE owned = 0 AND ready = 0 AND in_use = 0 AND damaged = 0
				  AND unit = 'piece' AND rate = 1 AND reserve = 0 AND active
				  AND ((id = 'd0000000-0000-4000-8000-000000000031' AND name = 'Chén mẫu'
				        AND basis = 'PERSON' AND minimum = 10 AND compensation = 10000)
				    OR (id = 'd0000000-0000-4000-8000-000000000032' AND name = 'Bàn mẫu'
				        AND basis = 'SETUP_TABLE' AND minimum = 1 AND compensation = 500000))
				""", Long.class)).isEqualTo(2);
		db.jdbc.update("UPDATE dishes SET name = 'Edited' WHERE name = 'Cơm nấm mẫu'");
		db.jdbc.update("UPDATE equipment_types SET minimum = 42 WHERE name = 'Chén mẫu'");
		db.jdbc.update("DELETE FROM equipment_types WHERE name = 'Bàn mẫu'");

		db.jdbc.execute(script);

		assertThat(db.jdbc.queryForObject("SELECT name FROM dishes", String.class)).isEqualTo("Edited");
		assertThat(db.jdbc.queryForObject("SELECT minimum FROM equipment_types", Integer.class)).isEqualTo(42);
		assertThat(db.count("equipment_types")).isEqualTo(1);
		assertThat(db.count("catalog_seed_runs")).isEqualTo(1);
	}


	@ParameterizedTest
	@ValueSource(strings = {"version", "checksum"})
	void mismatchedMarkerFailsWithoutChangingData(String field) {
		db.jdbc.execute(script);
		if (field.equals("version")) {
			db.jdbc.update("UPDATE catalog_seed_runs SET version = 'v2' WHERE family = 'homelab-demo'");
		} else {
			db.jdbc.update("UPDATE catalog_seed_runs SET checksum = repeat('2', 64) WHERE family = 'homelab-demo'");
		}
		var before = db.jdbc.queryForList("SELECT * FROM catalog_seed_runs WHERE family = 'homelab-demo'");
		var dishes = db.jdbc.queryForList("SELECT * FROM dishes");
		var equipment = db.jdbc.queryForList("SELECT * FROM equipment_types ORDER BY id");
		assertThatThrownBy(() -> db.jdbc.execute(script)).isInstanceOf(DataAccessException.class)
				.hasStackTraceContaining("Demo seed marker differs; operator review required");
		assertThat(db.jdbc.queryForList("SELECT * FROM catalog_seed_runs WHERE family = 'homelab-demo'"))
				.isEqualTo(before);
		assertThat(db.jdbc.queryForList("SELECT * FROM dishes")).isEqualTo(dishes);
		assertThat(db.jdbc.queryForList("SELECT * FROM equipment_types ORDER BY id")).isEqualTo(equipment);
		assertThat(db.count("ingredients")).isEqualTo(2);
		assertThat(db.count("recipe_lines")).isEqualTo(2);
	}


	@Test
	void existingCatalogIsNotAdopted() {
		db.jdbc.update("""
				INSERT INTO dish_categories (id, name, sort_order, active)
				VALUES ('d0000000-0000-4000-8000-000000000099', 'Existing', 1, true)
				""");
		assertThatThrownBy(() -> db.jdbc.execute(script)).isInstanceOf(DataAccessException.class);
		assertThat(db.count("dish_categories")).isEqualTo(1);
		assertThat(db.count("ingredients")).isZero();
		assertThat(db.count("catalog_seed_runs")).isZero();
	}


	@Test
	void lateFailureRollsBackEverything() {
		db.jdbc.execute("""
				CREATE FUNCTION reject_demo_equipment() RETURNS trigger LANGUAGE plpgsql AS $$
				BEGIN
					RAISE EXCEPTION 'Injected equipment failure';
				END; $$
				""");
		db.jdbc.execute("""
				CREATE TRIGGER reject_demo_equipment BEFORE INSERT ON equipment_types
				FOR EACH ROW EXECUTE FUNCTION reject_demo_equipment()
				""");

		assertThatThrownBy(() -> db.jdbc.execute(script)).isInstanceOf(DataAccessException.class);
		for (String table : java.util.List.of("dish_categories", "ingredients", "dishes", "recipe_lines",
				"equipment_types", "catalog_seed_runs")) {
			assertThat(db.count(table)).as(table).isZero();
		}
	}
}
