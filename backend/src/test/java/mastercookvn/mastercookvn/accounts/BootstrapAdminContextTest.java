package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
		"spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
				+ "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
				+ "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,"
				+ "org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration"})
@ActiveProfiles("bootstrap-admin")
class BootstrapAdminContextTest {
	@Autowired
	ApplicationContext context;

	@MockitoBean
	AccountRepository accounts;

	@MockitoBean
	RefreshSessionRepository sessions;

	@MockitoBean
	AccountAdministrationGuard guard;

	@MockitoBean
	AccountSecurityAudit audit;

	@MockitoBean
	BootstrapAdminRunner runner;

	@Test
	void operatorContextIsNonWebAndDoesNotRequireJwtInfrastructure() {
		assertThat(context).isNotInstanceOf(WebApplicationContext.class);
		assertThat(context.getBeansOfType(SecurityFilterChain.class)).isEmpty();
		assertThat(context.getBeansOfType(JwtDecoder.class)).isEmpty();
		assertThat(context.getBean(PasswordEncoder.class)).isNotNull();
		assertThat(context.getBean(Clock.class)).isNotNull();
		assertThat(context.getBean(BootstrapAdminService.class)).isNotNull();
	}
}
