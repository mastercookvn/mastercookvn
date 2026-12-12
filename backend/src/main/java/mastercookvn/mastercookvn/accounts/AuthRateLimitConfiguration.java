package mastercookvn.mastercookvn.accounts;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration
@Profile("api")
public class AuthRateLimitConfiguration {
	@Bean
	@Lazy
	AuthRateLimitPolicy authenticationRateLimitPolicy(Environment environment) {
		return AuthRateLimitPolicy.builder().secret(environment.getProperty("app.auth.rate-limit.secret", ""))
				.windowSeconds(environment.getProperty("app.auth.rate-limit.window-seconds", Integer.class, 60))
				.loginIp(environment.getProperty("app.auth.rate-limit.login-ip", Integer.class, 30))
				.loginPhone(environment.getProperty("app.auth.rate-limit.login-phone", Integer.class, 10))
				.registrationIp(environment.getProperty("app.auth.rate-limit.registration-ip", Integer.class, 5))
				.refreshIp(environment.getProperty("app.auth.rate-limit.refresh-ip", Integer.class, 60))
				.logoutIp(environment.getProperty("app.auth.rate-limit.logout-ip", Integer.class, 60)).build();
	}
}
