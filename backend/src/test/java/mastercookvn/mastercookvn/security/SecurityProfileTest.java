package mastercookvn.mastercookvn.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import mastercookvn.mastercookvn.api.ApiReviewConfiguration;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityProfileTest {
	@Test
	void reviewAndApiProfilesCannotBeCombined() {
		new ApplicationContextRunner().withUserConfiguration(ApiReviewConfiguration.class)
				.withBean(HttpSecurity.class, () -> mock(HttpSecurity.class))
				.withPropertyValues("spring.profiles.active=api,api-review").run(context -> {
					assertThat(context).hasFailed();
					assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(IllegalStateException.class)
							.hasRootCauseMessage("api and api-review profiles must not be combined");
				});
	}
}
