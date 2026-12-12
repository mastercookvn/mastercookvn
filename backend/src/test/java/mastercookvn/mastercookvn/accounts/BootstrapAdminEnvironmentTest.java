package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

class BootstrapAdminEnvironmentTest {
	@Test
	void rejectsMixedProfilesAndWebOverridesBeforeStartup() {
		for (String other : new String[]{"api", "api-review"}) {
			MockEnvironment environment = new MockEnvironment();
			environment.setActiveProfiles("bootstrap-admin", other);
			assertThatThrownBy(
					() -> new BootstrapAdminEnvironment().postProcessEnvironment(environment, new SpringApplication()))
					.isInstanceOf(IllegalStateException.class);
		}
		MockEnvironment environment = new MockEnvironment().withProperty("spring.main.web-application-type", "servlet");
		environment.setActiveProfiles("bootstrap-admin");
		assertThatThrownBy(
				() -> new BootstrapAdminEnvironment().postProcessEnvironment(environment, new SpringApplication()))
				.isInstanceOf(IllegalStateException.class);
	}


	@Test
	void selectsNonWebModeWithoutJwtConfiguration() {
		MockEnvironment environment = new MockEnvironment();
		environment.setActiveProfiles("bootstrap-admin");
		new BootstrapAdminEnvironment().postProcessEnvironment(environment, new SpringApplication());
		assertThat(environment.getProperty("spring.main.web-application-type")).isEqualTo("none");
		assertThat(environment.getProperty("app.jwt.secret")).isNull();
	}
}
