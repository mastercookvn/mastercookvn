package mastercookvn.mastercookvn.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfiguration implements WebMvcConfigurer {
	private final String[] allowedOrigins;

	private final boolean allowCredentials;

	public CorsConfiguration(@Value("${app.cors.allowed-origins}") String[] allowedOrigins, Environment environment) {
		this.allowedOrigins = allowedOrigins;
		this.allowCredentials = environment.acceptsProfiles(Profiles.of("api & !api-review"));
	}


	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/v1/**").allowedOrigins(allowedOrigins)
				.allowedMethods(HttpMethod.GET.name(), HttpMethod.HEAD.name(), HttpMethod.POST.name(),
						HttpMethod.PUT.name(), HttpMethod.PATCH.name(), HttpMethod.DELETE.name(),
						HttpMethod.OPTIONS.name())
				.allowedHeaders("*").allowCredentials(allowCredentials);
	}
}
