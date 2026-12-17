package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.*;

import jakarta.persistence.EntityManagerFactory;
import java.util.Map;
import javax.sql.DataSource;
import mastercookvn.mastercookvn.MastercookvnApplication;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.quartz.Scheduler;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.WebApplicationContext;

@ExtendWith(OutputCaptureExtension.class)
class CatalogSeedContextTest {
	@Test
	void realDryRunHasNoDatabaseWebOrSecurityInfrastructure(CapturedOutput output) {
		var app = new SpringApplication(MastercookvnApplication.class);
		app.setAdditionalProfiles("seed-catalog");
		var environment = new StandardEnvironment();
		environment.getPropertySources()
				.addFirst(new MapPropertySource("invalid-test-datasource",
						Map.of("spring.datasource.url", "not-a-jdbc-url-secret", "spring.datasource.driver-class-name",
								"missing.Driver", "spring.datasource.password", "password-secret")));
		app.setEnvironment(environment);
		try (var context = app.run()) {
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("not-a-jdbc-url-secret");
			assertThat(context).isNotInstanceOf(WebApplicationContext.class);
			for (var type : new Class<?>[]{DataSource.class, EntityManagerFactory.class, Flyway.class, Scheduler.class,
					JwtDecoder.class, SecurityFilterChain.class, CatalogSeedApplier.class}) {
				assertThat(context.getBeansOfType(type)).as(type.getSimpleName()).isEmpty();
			}
			assertThat(context.getBean(CatalogSeedRunner.class)).isNotNull();
			assertThat(output).contains("VALIDATED", "Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.")
					.doesNotContain("password-secret", "not-a-jdbc-url-secret");
		}
	}
}
