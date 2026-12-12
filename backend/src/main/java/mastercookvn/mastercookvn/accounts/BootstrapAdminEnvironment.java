package mastercookvn.mastercookvn.accounts;

import java.util.Map;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

public class BootstrapAdminEnvironment implements EnvironmentPostProcessor, Ordered {
	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		if (!environment.acceptsProfiles(Profiles.of("bootstrap-admin"))) {
			return;
		}
		if (environment.acceptsProfiles(Profiles.of("api", "api-review"))
				|| !"none".equalsIgnoreCase(environment.getProperty("spring.main.web-application-type", "none"))) {
			throw new IllegalStateException("bootstrap-admin must run alone in non-web mode.");
		}
		environment.getPropertySources().addFirst(
				new MapPropertySource("bootstrapAdminNonWeb", Map.of("spring.main.web-application-type", "none")));
	}


	@Override
	public int getOrder() {
		return ConfigDataEnvironmentPostProcessor.ORDER + 1;
	}
}
