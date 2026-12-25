package mastercookvn.mastercookvn.catalog.seed;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

public class CatalogSeedEnvironment implements EnvironmentPostProcessor, Ordered {
	private static final String QUARTZ = "org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration";

	private static final List<String> DATABASE = List.of(
			"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
			"org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
			"org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration");

	private static final Map<String, String> REQUIRED_APPLY = Map.ofEntries(Map.entry("spring.flyway.enabled", "true"),
			Map.entry("spring.flyway.validate-on-migrate", "true"),
			Map.entry("spring.flyway.validate-migration-naming", "true"),
			Map.entry("spring.flyway.clean-disabled", "true"),
			Map.entry("spring.flyway.skip-executing-migrations", "false"),
			Map.entry("spring.flyway.baseline-on-migrate", "false"),
			Map.entry("spring.flyway.locations", "classpath:db/migration"),
			Map.entry("spring.jpa.hibernate.ddl-auto", "validate"),
			Map.entry("spring.jpa.properties.hibernate.hbm2ddl.auto", "validate"),
			Map.entry("spring.jpa.generate-ddl", "false"), Map.entry("spring.sql.init.mode", "never"));

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		if (!environment.acceptsProfiles(Profiles.of("seed-catalog"))) {
			return;
		}
		try {
			enforce(environment);
		} catch (RuntimeException exception) {
			throw new IllegalStateException("Cấu hình seed-catalog không hợp lệ.");
		}
		try {
			var loader = new CatalogSeedLoader();
			var catalog = loader.load();
			var operations = loader.loadOperations();
			var inputs = new CatalogSeedInputs(catalog, operations, loader.loadFoodCost(catalog),
					loader.loadShowcase(catalog, operations));
			environment.getPropertySources()
					.addFirst(new MapPropertySource("catalogSeedInputs", Map.of("validated", inputs)));
		} catch (InvalidCatalogSeedException exception) {
			System.err.println("VALIDATION_FAILED");
			exception.issues().forEach(System.err::println);
			throw exception;
		}
	}


	private void enforce(ConfigurableEnvironment environment) {
		CatalogSeedSelection.parse(environment.getProperty(CatalogSeedSelection.PROPERTY));
		validateCommandIntent(environment);
		var mode = environment.getProperty("app.seed.catalog.apply", "false");
		if (!"true".equalsIgnoreCase(mode) && !"false".equalsIgnoreCase(mode)) {
			throw new IllegalStateException();
		}
		boolean apply = Boolean.parseBoolean(mode);
		var exclusions = new LinkedHashSet<>(Binder.get(environment)
				.bind("spring.autoconfigure.exclude", Bindable.listOf(String.class)).orElse(List.of()));
		if (apply) {
			if (DATABASE.stream().anyMatch(exclusions::contains)) {
				throw new IllegalStateException();
			}
			validateApplySettings(environment);
		} else {
			exclusions.addAll(DATABASE);
		}
		exclusions.add(QUARTZ);
		var safety = new LinkedHashMap<String, Object>();
		safety.put("app.seed.catalog.apply", mode.toLowerCase(Locale.ROOT));
		safety.put("spring.main.web-application-type", "none");
		safety.put("spring.main.banner-mode", "off");
		safety.put("spring.main.log-startup-info", "false");
		safety.put("spring.main.lazy-initialization", "false");
		safety.put("logging.level.root", "OFF");
		safety.put("logging.config", "");
		Binder.get(environment).bind("logging.level", Bindable.mapOf(String.class, String.class)).orElse(Map.of())
				.keySet().forEach(logger -> safety.put("logging.level." + logger, "OFF"));
		safety.put("spring.autoconfigure.exclude", String.join(",", exclusions));
		safety.put("spring.quartz.auto-startup", "false");
		if (apply) {
			safety.putAll(REQUIRED_APPLY);
		}
		environment.getPropertySources().addFirst(new MapPropertySource("catalogSeedSafety", safety));
	}


	private void validateCommandIntent(ConfigurableEnvironment environment) {
		if (environment.acceptsProfiles(Profiles.of("api", "api-review", "bootstrap-admin"))
				|| !"none".equalsIgnoreCase(environment.getProperty("spring.main.web-application-type", "none"))) {
			throw new IllegalStateException();
		}
		var arguments = environment.getPropertySources().get("commandLineArgs");
		if (arguments instanceof EnumerablePropertySource<?> source
				&& (source.getPropertyNames().length > 0 || source.containsProperty("nonOptionArgs"))) {
			throw new IllegalStateException();
		}
	}


	private void validateApplySettings(ConfigurableEnvironment environment) {
		REQUIRED_APPLY.forEach((property, expected) -> {
			if (!expected.equalsIgnoreCase(environment.getProperty(property, expected))) {
				throw new IllegalStateException();
			}
		});
		var jpaProperties = Binder.get(environment)
				.bind("spring.jpa.properties", Bindable.mapOf(String.class, String.class)).orElse(Map.of());
		for (var property : jpaProperties.keySet()) {
			if (List.of("jakarta.persistence.schema-generation.database.action",
					"javax.persistence.schema-generation.database.action",
					"jakarta.persistence.schema-generation.scripts.action",
					"javax.persistence.schema-generation.scripts.action").stream()
					.anyMatch(action -> property.equals(action) || property.startsWith(action + "."))
					|| property.startsWith("hibernate.hbm2ddl.auto.")) {
				throw new IllegalStateException();
			}
		}
		for (var property : List.of("spring.flyway.url", "spring.flyway.user", "spring.flyway.password",
				"spring.flyway.target", "spring.flyway.cherry-pick")) {
			if (environment.containsProperty(property)) {
				throw new IllegalStateException();
			}
		}
	}


	@Override
	public int getOrder() {
		return ConfigDataEnvironmentPostProcessor.ORDER + 1;
	}
}
