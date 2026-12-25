package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.*;

import java.util.Map;
import org.hibernate.tool.schema.Action;
import org.hibernate.tool.schema.spi.SchemaManagementToolCoordinator.ActionGrouping;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.SimpleCommandLinePropertySource;
import org.springframework.mock.env.MockEnvironment;

class CatalogSeedEnvironmentTest {
	private final CatalogSeedEnvironment guard = new CatalogSeedEnvironment();

	@Test
	void ordinaryProfilesAreUnchanged() {
		var env = new MockEnvironment();
		guard.postProcessEnvironment(env, new SpringApplication());
		assertThat(env.getProperty("spring.main.web-application-type")).isNull();
	}


	@Test
	void dryRunDefaultsMergeExclusionsAndForceNonWeb() {
		var env = seed(Map.of("spring.autoconfigure.exclude", "example.Other"));
		guard.postProcessEnvironment(env, new SpringApplication());
		assertThat(env.getProperty("app.seed.catalog.apply")).isEqualTo("false");
		assertThat(env.getProperty("spring.main.web-application-type")).isEqualTo("none");
		assertThat(env.getProperty("spring.autoconfigure.exclude")).contains("example.Other",
				"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
				"org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
				"org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration",
				"org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration");
	}


	@ParameterizedTest
	@ValueSource(strings = {"true", "TRUE", "false", "FALSE"})
	void acceptsOnlyExplicitBooleans(String value) {
		var env = seed(Map.of("app.seed.catalog.apply", value));
		guard.postProcessEnvironment(env, new SpringApplication());
		assertThat(env.getProperty("app.seed.catalog.apply")).isEqualTo(value.toLowerCase());
		assertThat(env.getProperty("spring.autoconfigure.exclude")).contains("QuartzAutoConfiguration");
		if (value.equalsIgnoreCase("true")) {
			assertThat(env.getProperty("spring.autoconfigure.exclude")).doesNotContain("DataSourceAutoConfiguration");
		}
	}


	@ParameterizedTest
	@ValueSource(strings = {"tru", "", " true ", "${secret-missing}"})
	void rejectsMalformedModeWithoutRawValue(String value) {
		var env = seed(Map.of("app.seed.catalog.apply", value));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class).hasNoCause()
				.hasMessage("Cấu hình seed-catalog không hợp lệ.");
	}


	@ParameterizedTest
	@ValueSource(strings = {"api", "api-review", "bootstrap-admin"})
	void rejectsMixedProfiles(String profile) {
		var env = seed(Map.of());
		env.setActiveProfiles("seed-catalog", profile);
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	@Test
	void rejectsWebAndArgumentsBeforeDatabaseInitialization() {
		var env = seed(Map.of("spring.main.web-application-type", "servlet"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
		var apply = seed(Map.of("app.seed.catalog.apply", "true"));
		apply.getPropertySources().addFirst(new SimpleCommandLinePropertySource("--typo=secret"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(apply, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class).hasMessageNotContaining("secret");
		var bare = seed(Map.of("app.seed.catalog.apply", "true"));
		bare.getPropertySources().addFirst(new SimpleCommandLinePropertySource("secret"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(bare, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	@ParameterizedTest
	@ValueSource(strings = {"spring.flyway.enabled", "spring.flyway.validate-on-migrate",
			"spring.flyway.validate-migration-naming"})
	void rejectsDisabledMigrationSafety(String key) {
		var env = seed(Map.of("app.seed.catalog.apply", "true", key, "false"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	@ParameterizedTest
	@ValueSource(strings = {"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
			"org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
			"org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"})
	void rejectsApplyInfrastructureExclusions(String exclusion) {
		var env = seed(Map.of("app.seed.catalog.apply", "true", "spring.autoconfigure.exclude", exclusion));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	@Test
	void acceptsDatasetSelectionProperty() {
		var env = seed(Map.of("app.seed.catalog.datasets", "catalog, OPERATIONS, foodCost, showcase"));
		guard.postProcessEnvironment(env, new SpringApplication());
	}


	@ParameterizedTest
	@ValueSource(strings = {"", " ", "unknown", "catalog,", "catalog,catalog", "food-cost"})
	void rejectsInvalidDatasetSelection(String value) {
		var env = seed(Map.of("app.seed.catalog.datasets", value));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class).hasNoCause()
				.hasMessage("Cấu hình seed-catalog không hợp lệ.");
	}


	@Test
	void applyResolvesToEffectiveHibernateValidation() {
		var env = seed(Map.of("app.seed.catalog.apply", "true"));
		guard.postProcessEnvironment(env, new SpringApplication());
		var settings = Binder.get(env).bind("spring.jpa.properties", Bindable.mapOf(String.class, String.class))
				.orElse(Map.of());
		assertThat(ActionGrouping.interpret(settings).getDatabaseAction()).isEqualTo(Action.VALIDATE);
		assertThat(ActionGrouping.interpret(java.util.Set.of("orm"), settings)).singleElement().satisfies(group -> {
			assertThat(group.getDatabaseAction()).isEqualTo(Action.VALIDATE);
			assertThat(group.getScriptAction()).isEqualTo(Action.NONE);
		});
	}


	@ParameterizedTest
	@ValueSource(strings = {"jakarta.persistence.schema-generation.database.action",
			"javax.persistence.schema-generation.database.action",
			"jakarta.persistence.schema-generation.scripts.action",
			"javax.persistence.schema-generation.scripts.action",
			"jakarta.persistence.schema-generation.database.action.orm",
			"javax.persistence.schema-generation.database.action.orm",
			"jakarta.persistence.schema-generation.scripts.action.orm",
			"javax.persistence.schema-generation.scripts.action.orm", "hibernate.hbm2ddl.auto.orm"})
	void rejectsActionsThatBypassEffectiveValidation(String action) {
		var env = seed(Map.of("app.seed.catalog.apply", "true", "spring.jpa.properties." + action, "none"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class).hasNoCause();
	}


	@Test
	void rejectsSchemaMutationInsteadOfValidation() {
		var env = seed(Map.of("app.seed.catalog.apply", "true", "spring.jpa.hibernate.ddl-auto", "update"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	@ParameterizedTest
	@ValueSource(strings = {"spring.jpa.generate-ddl", "spring.flyway.baseline-on-migrate"})
	void rejectsImplicitSchemaGenerationOrMigrationSkipping(String property) {
		var env = seed(Map.of("app.seed.catalog.apply", "true", property, "true"));
		assertThatThrownBy(() -> guard.postProcessEnvironment(env, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	private MockEnvironment seed(Map<String, Object> properties) {
		var env = new MockEnvironment();
		env.setActiveProfiles("seed-catalog");
		env.getPropertySources().addFirst(new MapPropertySource("test", properties));
		return env;
	}
}
