package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

class CatalogSeedProcessIT {
	@TempDir
	Path outputDirectory;

	@Test
	void dryRunExitsWithoutAnyDatabaseConnection() throws Exception {
		try (var trap = new ServerSocket(0, 8, InetAddress.getLoopbackAddress())) {
			trap.setSoTimeout(200);
			var result = launch(Map.of("SPRING_DATASOURCE_URL",
					"jdbc:postgresql://localhost:" + trap.getLocalPort() + "/unreachable?password=query-secret",
					"SPRING_DATASOURCE_USERNAME", "user-secret", "SPRING_DATASOURCE_PASSWORD", "password-secret"));
			assertThat(result.exit()).isZero();
			var seed = new CatalogSeedLoader().load();
			assertThat(result.output()).contains("mode=dry-run", "VALIDATED", "version=" + seed.version(),
					"checksum=" + seed.checksum(), "categories=" + seed.counts().categories(),
					"dishes=" + seed.counts().dishes(), "ingredients=" + seed.counts().ingredients(),
					"recipeLines=" + seed.counts().recipeLines(), "foodCostVersion=food-cost-v1",
					"Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.");
			assertRedacted(result);
			org.assertj.core.api.Assertions.assertThatThrownBy(trap::accept)
					.isInstanceOf(java.net.SocketTimeoutException.class);
		}
	}


	@Test
	void dryRunIgnoresInvalidDatasourceDriverAndUrl() throws Exception {
		var result = launch(Map.of("SPRING_DATASOURCE_URL", "malformed-url-secret",
				"SPRING_DATASOURCE_DRIVER_CLASS_NAME", "missing.Driver"));
		assertThat(result.exit()).isZero();
		assertThat(result.output()).contains("VALIDATED").doesNotContain("malformed-url-secret");
	}


	@Test
	void malformedApplyConfigurationDoesNotLeakFrameworkCauses() throws Exception {
		var result = launch(Map.of("APP_SEED_CATALOG_APPLY", "true", "SPRING_DATASOURCE_URL",
				"malformed-password-secret?token=query-secret", "SPRING_DATASOURCE_DRIVER_CLASS_NAME",
				"missing.password-secret.Driver", "LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_BOOT", "TRACE",
				"LOGGING_LEVEL_COM_ZAXXER_HIKARI", "DEBUG"));
		assertThat(result.exit()).isNotZero();
		assertRedacted(result);
	}


	@Test
	void resolvedSeedProfileAlsoRedactsStartupFailure() throws Exception {
		var result = launch(Map.of("SPRING_PROFILES_ACTIVE", "", "SPRING_APPLICATION_JSON", """
				{"spring":{"profiles":{"active":"seed-catalog"},
				"datasource":{"driver-class-name":"missing.password-secret.Driver"}},
				"app":{"seed":{"catalog":{"apply":true}}}}
				"""));
		assertThat(result.exit()).isNotZero();
		assertRedacted(result);
	}


	@Test
	void unsafeModesProfilesWebAndArgumentsFailBeforeDatabaseEffects() throws Exception {
		try (var trap = new ServerSocket(0, 8, InetAddress.getLoopbackAddress())) {
			trap.setSoTimeout(200);
			var database = "jdbc:postgresql://localhost:" + trap.getLocalPort() + "/unreachable";
			for (var settings : List.of(Map.of("APP_SEED_CATALOG_APPLY", "tru-password-secret"),
					Map.of("APP_SEED_CATALOG_APPLY", "${missing-password-secret}"),
					Map.of("SPRING_PROFILES_ACTIVE", "seed-catalog,api"),
					Map.of("SPRING_PROFILES_ACTIVE", "seed-catalog,api-review"),
					Map.of("SPRING_PROFILES_ACTIVE", "seed-catalog,bootstrap-admin"),
					Map.of("SPRING_MAIN_WEB_APPLICATION_TYPE", "servlet"),
					Map.of("APP_SEED_CATALOG_APPLY", "true", "SPRING_FLYWAY_ENABLED", "false"),
					Map.of("APP_SEED_CATALOG_APPLY", "true", "SPRING_JPA_HIBERNATE_DDL_AUTO", "update"),
					Map.of("APP_SEED_CATALOG_APPLY", "true", "APP_SEED_CATALOG_DATASETS", "unknown"))) {
				var properties = new LinkedHashMap<>(settings);
				properties.put("SPRING_DATASOURCE_URL", database);
				var result = launch(properties);
				assertThat(result.exit()).as(settings.keySet().toString()).isNotZero();
				assertThat(result.output()).doesNotContain("APPLIED", "VALIDATED");
				assertRedacted(result);
			}
			for (var argument : List.of("--apply", "--app.seed.catalog.apply=false", "password-secret",
					"--=password-secret")) {
				var result = launch(Map.of("APP_SEED_CATALOG_APPLY", "true", "SPRING_DATASOURCE_URL", database),
						argument);
				assertThat(result.exit()).isNotZero();
				assertRedacted(result);
			}
			org.assertj.core.api.Assertions.assertThatThrownBy(trap::accept)
					.isInstanceOf(java.net.SocketTimeoutException.class);
		}
	}


	@Test
	void schemaDriftFailsBeforeAnyCatalogWritesInOwnedTestSchema() throws Exception {
		var dataSource = CatalogSeedTestDatabase.configuredDataSource();
		var url = dataSource.getUrl();
		try (var connection = dataSource.getConnection();
				var statement = connection.createStatement();
				var identity = statement.executeQuery("SELECT current_database(), current_user")) {
			assertThat(identity.next()).isTrue();
			assertThat(identity.getString(1)).isEqualTo("mastercookvn_test");
			assertThat(identity.getString(2)).isEqualTo(dataSource.getUsername());
		}
		var schema = "catalog_seed_process_it_" + UUID.randomUUID().toString().replace("-", "");
		var jdbc = new JdbcTemplate(dataSource);
		jdbc.execute("CREATE SCHEMA " + schema);
		try {
			dataSource.setSchema(schema);
			Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load().migrate();
			jdbc.execute("ALTER TABLE customers RENAME COLUMN phone TO phone_schema_drift");
			var before = snapshot(jdbc);
			var result = launch(Map.of("APP_SEED_CATALOG_APPLY", "true", "SPRING_DATASOURCE_URL",
					url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema, "SPRING_DATASOURCE_USERNAME",
					dataSource.getUsername(), "SPRING_DATASOURCE_PASSWORD", dataSource.getPassword(),
					"SPRING_FLYWAY_SCHEMAS", schema, "SPRING_FLYWAY_DEFAULT_SCHEMA", schema,
					"SPRING_JPA_PROPERTIES_HIBERNATE_DEFAULT_SCHEMA", schema));
			assertThat(result.exit()).withFailMessage(result.output()).isNotZero();
			assertThat(result.output()).doesNotContain("APPLIED", "ALREADY_APPLIED", "VALIDATED");
			assertThat(snapshot(jdbc)).isEqualTo(before);
			for (var table : List.of("dish_categories", "ingredients", "dishes", "recipe_lines", "catalog_seed_runs")) {
				assertThat(jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class)).isZero();
			}
		} finally {
			jdbc.execute("SET lock_timeout = '5s'; DROP SCHEMA " + schema + " CASCADE");
		}
	}


	@Test
	void applyRerunAndConflictUseOnlyOwnedTestSchema() throws Exception {
		var dataSource = CatalogSeedTestDatabase.configuredDataSource();
		var url = dataSource.getUrl();
		try (var connection = dataSource.getConnection();
				var statement = connection.createStatement();
				var identity = statement.executeQuery("SELECT current_database(), current_user")) {
			assertThat(identity.next()).isTrue();
			assertThat(identity.getString(1)).isEqualTo("mastercookvn_test");
			assertThat(identity.getString(2)).isEqualTo(dataSource.getUsername());
		}
		var schema = "catalog_seed_process_it_" + UUID.randomUUID().toString().replace("-", "");
		var jdbc = new JdbcTemplate(dataSource);
		jdbc.execute("CREATE SCHEMA " + schema);
		try {
			dataSource.setSchema(schema);
			Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load().migrate();
			CatalogSeedTestDatabase.insertExpectedAccounts(jdbc);
			var properties = Map.of("APP_SEED_CATALOG_APPLY", "true", "SPRING_DATASOURCE_URL",
					url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema, "SPRING_DATASOURCE_USERNAME",
					dataSource.getUsername(), "SPRING_DATASOURCE_PASSWORD", dataSource.getPassword(),
					"SPRING_FLYWAY_SCHEMAS", schema, "SPRING_FLYWAY_DEFAULT_SCHEMA", schema,
					"SPRING_JPA_PROPERTIES_HIBERNATE_DEFAULT_SCHEMA", schema);
			var first = launch(properties);
			assertThat(first.exit()).withFailMessage(first.output()).isZero();
			assertThat(first.output()).contains("catalog=APPLIED", "operations=APPLIED", "foodCost=APPLIED",
					"showcase=APPLIED", "target=");
			var seed = new CatalogSeedLoader().load();
			assertThat(jdbc.queryForObject("SELECT count(*) FROM dish_categories", Integer.class))
					.isEqualTo(seed.counts().categories());
			assertThat(jdbc.queryForObject("SELECT count(*) FROM ingredients", Integer.class))
					.isEqualTo(seed.counts().ingredients());
			assertThat(jdbc.queryForObject("SELECT count(*) FROM dishes", Integer.class))
					.isEqualTo(seed.counts().dishes());
			assertThat(jdbc.queryForObject("SELECT count(*) FROM recipe_lines", Integer.class))
					.isEqualTo(seed.counts().recipeLines());
			assertThat(jdbc.queryForObject("SELECT count(*) FROM catalog_seed_runs", Integer.class)).isEqualTo(4);
			var before = snapshot(jdbc);
			var second = launch(properties);
			assertThat(second.exit()).withFailMessage(second.output()).isZero();
			assertThat(second.output()).contains("catalog=ALREADY_APPLIED", "operations=ALREADY_APPLIED",
					"foodCost=ALREADY_APPLIED", "showcase=ALREADY_APPLIED");
			assertThat(snapshot(jdbc)).isEqualTo(before);
			jdbc.update("UPDATE catalog_seed_runs SET checksum = ?", "0".repeat(64));
			before = snapshot(jdbc);
			var conflict = launch(properties);
			assertThat(conflict.exit()).isNotZero();
			assertThat(conflict.output()).doesNotContain("ALREADY_APPLIED");
			assertThat(snapshot(jdbc)).isEqualTo(before);
		} finally {
			jdbc.execute("SET lock_timeout = '5s'; DROP SCHEMA " + schema + " CASCADE");
		}
	}


	private Map<String, List<Map<String, Object>>> snapshot(JdbcTemplate jdbc) {
		var rows = new LinkedHashMap<String, List<Map<String, Object>>>();
		for (var table : jdbc.queryForList(
				"SELECT tablename FROM pg_tables WHERE schemaname = current_schema() ORDER BY tablename",
				String.class)) {
			rows.put(table, jdbc.queryForList("SELECT * FROM " + table + " ORDER BY 1"));
		}
		return rows;
	}


	private void assertRedacted(ProcessResult result) {
		assertThat(result.output()).doesNotContain("password-secret", "query-secret", "user-secret");
	}


	private ProcessResult launch(Map<String, String> overrides, String... args) throws Exception {
		var command = new ArrayList<String>();
		command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
		command.add("-Dspring.devtools.restart.enabled=false");
		command.add("-cp");
		command.add(System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")));
		command.add("mastercookvn.mastercookvn.MastercookvnApplication");
		command.addAll(List.of(args));
		var builder = new ProcessBuilder(command);
		builder.environment().keySet()
				.removeIf(key -> key.startsWith("SPRING_") || key.startsWith("APP_") || key.startsWith("JWT_")
						|| key.startsWith("AUTH_") || key.startsWith("STORAGE_") || key.startsWith("TEST_DATABASE_")
						|| key.startsWith("LOGGING_") || key.startsWith("DB_") || key.startsWith("DATABASE_")
						|| List.of("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "SPRING_APPLICATION_JSON")
								.contains(key));
		builder.environment().put("SPRING_PROFILES_ACTIVE", "seed-catalog");
		builder.environment().putAll(overrides);
		var output = outputDirectory.resolve(UUID.randomUUID() + ".log");
		builder.redirectErrorStream(true).redirectOutput(output.toFile());
		var process = builder.start();
		try {
			assertThat(process.waitFor(Duration.ofSeconds(45).toMillis(), TimeUnit.MILLISECONDS))
					.as("owned seed process must terminate promptly").isTrue();
			var text = Files.readString(output);
			System.out.printf("seed-child exit=%d%n%s%n", process.exitValue(), text);
			return new ProcessResult(process.exitValue(), text);
		} finally {
			if (process.isAlive()) {
				process.destroyForcibly();
				assertThat(process.waitFor(5, TimeUnit.SECONDS)).isTrue();
			}
		}
	}

	private record ProcessResult(int exit, String output) {
	}
}
