package mastercookvn.mastercookvn.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DishImageMigrationIT {
	private static final String IMAGE_URL = "https://example.com/dish.jpg?size=original&lang=vi";

	private final String databaseUrl = System.getenv().getOrDefault("TEST_DATABASE_URL",
			"jdbc:postgresql://localhost:5432/mastercookvn_test");

	private final String username = System.getenv().getOrDefault("TEST_DATABASE_USERNAME", "mastercookvn_test");

	private final String password = System.getenv().getOrDefault("TEST_DATABASE_PASSWORD", "mastercookvn_test");

	private final String schema = "dish_image_it_" + UUID.randomUUID().toString().replace("-", "");

	private final UUID categoryId = UUID.randomUUID();

	private final UUID uploaderId = UUID.randomUUID();

	private final UUID attachmentId = UUID.randomUUID();

	private Connection connection;

	private boolean schemaCreated;

	@BeforeEach
	void createTestSchema() throws SQLException {
		connection = DriverManager.getConnection(databaseUrl, username, password);
		try (var statement = connection.createStatement();
				var result = statement.executeQuery("SELECT current_database()")) {
			assertThat(result.next()).isTrue();
			assertThat(result.getString(1)).as("Only a dedicated *_test database is allowed").endsWith("_test");
		}
		try (var statement = connection.createStatement()) {
			statement.execute("CREATE SCHEMA " + schema);
			schemaCreated = true;
		}
		connection.setSchema(schema);
	}


	@AfterEach
	void removeTestSchema() throws SQLException {
		if (connection != null) {
			try (var testConnection = connection) {
				if (schemaCreated) {
					try (var statement = testConnection.createStatement()) {
						statement.execute("DROP SCHEMA " + schema + " CASCADE");
					}
				}
			}
		}
	}


	@Test
	void upgradesExistingAttachmentDishWithoutDataLoss() throws SQLException {
		migrate("10");
		createFixtures();
		UUID dishId = UUID.randomUUID();
		try (var insert = connection.prepareStatement("""
				INSERT INTO dishes (id, category_id, name, image_id, standard_price, available)
				VALUES (?, ?, 'Existing dish', ?, 450000, true)
				""")) {
			insert.setObject(1, dishId);
			insert.setObject(2, categoryId);
			insert.setObject(3, attachmentId);
			insert.executeUpdate();
		}

		migrate(null);

		try (var query = connection.prepareStatement("""
				SELECT image_id, external_image_url, category_id, standard_price, name, available
				FROM dishes WHERE id = ?
				""")) {
			query.setObject(1, dishId);
			try (var result = query.executeQuery()) {
				assertThat(result.next()).isTrue();
				assertThat(result.getObject("image_id", UUID.class)).isEqualTo(attachmentId);
				assertThat(result.getString("external_image_url")).isNull();
				assertThat(result.getObject("category_id", UUID.class)).isEqualTo(categoryId);
				assertThat(result.getBigDecimal("standard_price")).isEqualByComparingTo("450000");
				assertThat(result.getString("name")).isEqualTo("Existing dish");
				assertThat(result.getBoolean("available")).isTrue();
			}
		}
		try (var query = connection
				.prepareStatement("SELECT uploaded_by_id, storage_key FROM attachments WHERE id = ?")) {
			query.setObject(1, attachmentId);
			try (var result = query.executeQuery()) {
				assertThat(result.next()).isTrue();
				assertThat(result.getObject("uploaded_by_id", UUID.class)).isEqualTo(uploaderId);
				assertThat(result.getString("storage_key")).isEqualTo("dish-images/existing.jpg");
			}
		}
		SQLException missingAttachment = assertThrows(SQLException.class, () -> insertDish(UUID.randomUUID(), null));
		assertThat(missingAttachment.getSQLState()).isEqualTo("23503");
	}


	@Test
	void freshSchemaAcceptsEitherSourceOrNeither() throws SQLException {
		migrate(null);
		createFixtures();
		UUID attachmentDish = insertDish(attachmentId, null);
		UUID externalDish = insertDish(null, IMAGE_URL);
		UUID noImageDish = insertDish(null, null);

		try (var query = connection.prepareStatement("SELECT image_id, external_image_url FROM dishes WHERE id = ?")) {
			query.setObject(1, attachmentDish);
			try (var result = query.executeQuery()) {
				assertThat(result.next()).isTrue();
				assertThat(result.getObject("image_id", UUID.class)).isEqualTo(attachmentId);
				assertThat(result.getString("external_image_url")).isNull();
			}
			query.setObject(1, externalDish);
			try (var result = query.executeQuery()) {
				assertThat(result.next()).isTrue();
				assertThat(result.getObject("image_id")).isNull();
				assertThat(result.getString("external_image_url")).isEqualTo(IMAGE_URL);
			}
			query.setObject(1, noImageDish);
			try (var result = query.executeQuery()) {
				assertThat(result.next()).isTrue();
				assertThat(result.getObject("image_id")).isNull();
				assertThat(result.getString("external_image_url")).isNull();
			}
		}
	}


	@Test
	void databaseRejectsTwoImageSources() throws SQLException {
		migrate(null);
		createFixtures();
		SQLException insertFailure = assertThrows(SQLException.class, () -> insertDish(attachmentId, IMAGE_URL));
		assertImageConstraint(insertFailure);

		UUID attachmentDish = insertDish(attachmentId, null);
		try (var update = connection.prepareStatement("UPDATE dishes SET external_image_url = ? WHERE id = ?")) {
			update.setString(1, IMAGE_URL);
			update.setObject(2, attachmentDish);
			assertImageConstraint(assertThrows(SQLException.class, update::executeUpdate));
		}
		UUID externalDish = insertDish(null, IMAGE_URL);
		try (var update = connection.prepareStatement("UPDATE dishes SET image_id = ? WHERE id = ?")) {
			update.setObject(1, attachmentId);
			update.setObject(2, externalDish);
			assertImageConstraint(assertThrows(SQLException.class, update::executeUpdate));
		}
	}


	@Test
	void externalImageColumnPreservesLongQueryString() throws SQLException {
		migrate(null);
		createFixtures();
		String longUrl = IMAGE_URL + "&token=" + "aB09%2F".repeat(100) + "&name=G%C3%A0&width=1920";
		assertThat(longUrl.length()).isGreaterThan(255);
		UUID dishId = insertDish(null, longUrl);

		try (var query = connection.prepareStatement("SELECT external_image_url FROM dishes WHERE id = ?")) {
			query.setObject(1, dishId);
			try (var result = query.executeQuery()) {
				assertThat(result.next()).isTrue();
				assertThat(result.getString(1)).isEqualTo(longUrl);
			}
		}
	}


	private void migrate(String target) {
		var configuration = Flyway.configure().dataSource(databaseUrl, username, password).schemas(schema)
				.defaultSchema(schema);
		if (target != null) {
			configuration.target(target);
		}
		configuration.load().migrate();
	}


	private void createFixtures() throws SQLException {
		try (var insert = connection.prepareStatement("""
				INSERT INTO accounts (id, phone, password_hash, display_name, status)
				VALUES (?, '0900000001', '{bcrypt}test-fixture-not-for-login', 'Image uploader', 'ACTIVE')
				""")) {
			insert.setObject(1, uploaderId);
			insert.executeUpdate();
		}
		try (var insert = connection.prepareStatement(
				"""
						INSERT INTO attachments (id, storage_key, original_name, content_type, size, uploaded_by_id, uploaded_at)
						VALUES (?, 'dish-images/existing.jpg', 'existing.jpg', 'image/jpeg', 123, ?, current_timestamp)
						""")) {
			insert.setObject(1, attachmentId);
			insert.setObject(2, uploaderId);
			insert.executeUpdate();
		}
		try (var insert = connection.prepareStatement("""
				INSERT INTO dish_categories (id, name, sort_order, active)
				VALUES (?, 'Main course', 1, true)
				""")) {
			insert.setObject(1, categoryId);
			insert.executeUpdate();
		}
	}


	private UUID insertDish(UUID imageId, String externalImageUrl) throws SQLException {
		UUID dishId = UUID.randomUUID();
		try (PreparedStatement insert = connection.prepareStatement("""
				INSERT INTO dishes (id, category_id, name, image_id, external_image_url, standard_price, available)
				VALUES (?, ?, 'Image test dish', ?, ?, 450000, true)
				""")) {
			insert.setObject(1, dishId);
			insert.setObject(2, categoryId);
			insert.setObject(3, imageId);
			insert.setString(4, externalImageUrl);
			insert.executeUpdate();
		}
		return dishId;
	}


	private void assertImageConstraint(SQLException failure) {
		assertThat(failure.getSQLState()).isEqualTo("23514");
		assertThat(failure.getMessage()).contains("ck_dishes_single_image_source");
	}
}
