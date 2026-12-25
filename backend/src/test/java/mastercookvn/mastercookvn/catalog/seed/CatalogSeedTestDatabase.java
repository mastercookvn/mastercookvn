package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

final class CatalogSeedTestDatabase implements AutoCloseable {
	final String schema = "catalog_seed_it_" + UUID.randomUUID().toString().replace("-", "");

	final DriverManagerDataSource dataSource;

	final JdbcTemplate jdbc;

	private AnnotationConfigApplicationContext context;

	CatalogSeedTestDatabase() throws SQLException {
		dataSource = configuredDataSource();
		jdbc = new JdbcTemplate(dataSource);
		try (var connection = dataSource.getConnection();
				var statement = connection.createStatement();
				var result = statement.executeQuery("SELECT current_database()")) {
			assertThat(result.next()).isTrue();
			assertThat(result.getString(1)).as("DDL is authorized only in a disposable *_test database")
					.endsWith("_test");
		}
		jdbc.execute("CREATE SCHEMA " + schema);
		dataSource.setSchema(schema);
	}


	static DriverManagerDataSource configuredDataSource() {
		var dataSource = new DriverManagerDataSource(
				System.getenv().getOrDefault("TEST_DATABASE_URL", "jdbc:postgresql://localhost:5433/mastercookvn_test"),
				System.getenv().getOrDefault("TEST_DATABASE_USERNAME", "mastercookvn_test"),
				System.getenv().getOrDefault("TEST_DATABASE_PASSWORD", "mastercookvn_test"));
		var properties = new Properties();
		properties.setProperty("connectTimeout", "3");
		dataSource.setConnectionProperties(properties);
		return dataSource;
	}


	void migrate(String target) {
		var config = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema);
		if (target != null) {
			config.target(target);
		}
		config.load().migrate();
	}


	void insertExpectedAccounts() {
		insertExpectedAccounts(jdbc);
	}


	static void insertExpectedAccounts(JdbcTemplate jdbc) {
		for (var account : java.util.List.of(
				new String[]{"5c80cb3a-9ff6-4382-b55e-86970b68d1b5", "0909909909", "BRANCH_MANAGER"},
				new String[]{"4a923c71-b658-4e8d-9f20-167a8c3d502e", "0900000001", "CUSTOMER"},
				new String[]{"8c1e3a56-27d4-4b90-a681-5ef932dc074b", "0900000002", "CONSULTANT"},
				new String[]{"f62b190d-83a7-4c51-956e-0d742ab83916", "0900000003", "ACCOUNTANT"},
				new String[]{"ab5078e2-419c-46d3-8f65-72c190eab834", "0900000004", "STOREKEEPER"},
				new String[]{"76ec493a-d125-48b0-a397-e85f612c904d", "0900000005", "HR_MANAGER"})) {
			var id = UUID.fromString(account[0]);
			jdbc.update("INSERT INTO accounts (id, phone, password_hash, display_name, status) VALUES (?, ?, ?, ?, ?)",
					id, account[1], "test-only", "Fixture", "ACTIVE");
			jdbc.update("INSERT INTO account_roles (account_id, role_id) SELECT ?, id FROM roles WHERE code = ?", id,
					account[2]);
		}
	}


	CatalogSeedApplier applier() {
		if (context == null) {
			context = new AnnotationConfigApplicationContext();
			context.getEnvironment().setActiveProfiles("seed-catalog");
			context.getEnvironment().getPropertySources()
					.addFirst(new MapPropertySource("seed-test", Map.of("app.seed.catalog.apply", "true")));
			context.register(Transactions.class);
			context.registerBean("transactionManager", JdbcTransactionManager.class,
					() -> new JdbcTransactionManager(dataSource));
			context.registerBean(CatalogSeedStore.class, () -> new CatalogSeedStore(jdbc));
			context.registerBean(CatalogSeedApplier.class,
					() -> new CatalogSeedApplier(context.getBean(CatalogSeedStore.class)));
			context.refresh();
		}
		return context.getBean(CatalogSeedApplier.class);
	}


	long count(String table) {
		return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
	}


	Map<String, Long> unrelatedCounts() {
		Map<String, Long> counts = new LinkedHashMap<>();
		var tables = jdbc.queryForList("""
				SELECT tablename FROM pg_tables WHERE schemaname = ? ORDER BY tablename
				""", String.class, schema);
		for (var table : tables) {
			if (!java.util.Set.of("dish_categories", "ingredients", "dishes", "recipe_lines", "catalog_seed_runs",
					"catalog_seed_guard", "flyway_schema_history").contains(table)) {
				counts.put(table, count(table));
			}
		}
		return counts;
	}


	void assertCatalogCounts(ValidatedCatalogSeed seed) {
		assertThat(count("dish_categories")).isEqualTo(seed.counts().categories());
		assertThat(count("ingredients")).isEqualTo(seed.counts().ingredients());
		assertThat(count("dishes")).isEqualTo(seed.counts().dishes());
		assertThat(count("recipe_lines")).isEqualTo(seed.counts().recipeLines());
		assertThat(count("catalog_seed_runs")).isEqualTo(3);
	}


	void assertEmptyCatalog() {
		for (var table : java.util.List.of("dish_categories", "ingredients", "dishes", "recipe_lines",
				"catalog_seed_runs")) {
			assertThat(count(table)).as(table).isZero();
		}
	}


	void awaitBlockedBy(int blocker) {
		awaitBlockedBy(blocker, 1);
	}


	void awaitBlockedBy(int blocker, int expectedWaiters) {
		long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
		while (System.nanoTime() < deadline) {
			Long blocked = jdbc.queryForObject("""
					WITH RECURSIVE blocked(pid) AS (
						SELECT pid FROM pg_stat_activity
						WHERE datname = current_database() AND ? = ANY(pg_blocking_pids(pid))
						UNION
						SELECT activity.pid FROM pg_stat_activity activity
						JOIN blocked ON blocked.pid = ANY(pg_blocking_pids(activity.pid))
						WHERE activity.datname = current_database()
					)
					SELECT count(*) FROM blocked
					""", Long.class, blocker);
			if (blocked != null && blocked == expectedWaiters) {
				return;
			}
			Thread.onSpinWait();
		}
		throw new AssertionError("Seed did not expose " + expectedWaiters + " database lock waiters");
	}


	Connection transaction() throws SQLException {
		var connection = dataSource.getConnection();
		connection.setAutoCommit(false);
		return connection;
	}


	static int pid(Connection connection) throws SQLException {
		try (var statement = connection.createStatement();
				var result = statement.executeQuery("SELECT pg_backend_pid()")) {
			result.next();
			return result.getInt(1);
		}
	}


	@Override
	public void close() {
		if (context != null) {
			context.close();
		}
		jdbc.execute("SET lock_timeout = '5s'; DROP SCHEMA " + schema + " CASCADE");
	}

	@Configuration(proxyBeanMethods = false)
	@EnableTransactionManagement(proxyTargetClass = true)
	static class Transactions {
	}
}
