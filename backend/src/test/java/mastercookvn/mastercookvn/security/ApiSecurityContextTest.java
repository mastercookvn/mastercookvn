package mastercookvn.mastercookvn.security;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import mastercookvn.mastercookvn.accounts.AccountLoginService;
import mastercookvn.mastercookvn.accounts.AccountRepository;
import mastercookvn.mastercookvn.accounts.AccountOperations;
import mastercookvn.mastercookvn.accounts.AccountService;
import mastercookvn.mastercookvn.accounts.AuthenticationOperations;
import mastercookvn.mastercookvn.accounts.DefaultAuthenticationOperations;
import mastercookvn.mastercookvn.accounts.ReviewAccountOperations;
import mastercookvn.mastercookvn.accounts.ReviewAuthenticationOperations;
import mastercookvn.mastercookvn.accounts.TokenLifecycleService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import mastercookvn.mastercookvn.api.ApiAccess;
import mastercookvn.mastercookvn.api.ApiReviewConfiguration;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
		"spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration",
		"app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="})
@AutoConfigureMockMvc
@ActiveProfiles("api")
@Import(ApiSecurityContextTest.UnclassifiedController.class)
class ApiSecurityContextTest {
	@MockitoBean
	mastercookvn.mastercookvn.accounts.AuthenticationCleanupJob cleanupJob;

	@MockitoBean
	mastercookvn.mastercookvn.accounts.AuthRateLimitService rateLimits;

	@MockitoBean
	private AccountLoginService login;

	@MockitoBean
	private mastercookvn.mastercookvn.accounts.AccountRegistrationService registration;

	@MockitoBean
	private mastercookvn.mastercookvn.accounts.AccountPasswordService passwords;

	@MockitoBean
	private mastercookvn.mastercookvn.accounts.AccountSecurityAudit audit;

	@MockitoBean
	private TokenLifecycleService tokens;

	@MockitoBean
	private AccountRepository accounts;

	@MockitoBean
	private mastercookvn.mastercookvn.booking.BookingOperations bookingOperations;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ApplicationContext context;

	@Test
	void everyApplicationControllerIsProxiedAndHasExplicitAccessMetadata() {
		var controllers = context.getBeansWithAnnotation(RestController.class);
		assertThat(controllers).hasSize(13);
		controllers.values().forEach(controller -> {
			assertThat(AopUtils.isAopProxy(controller)).isTrue();
			Class<?> target = AopUtils.getTargetClass(controller);
			if (target != UnclassifiedController.class) {
				for (var method : target.getDeclaredMethods()) {
					assertThat(method.getAnnotation(ApiAccess.class)).as(method.toString()).isNotNull();
				}
			}
		});
		assertThat(context.getBeansOfType(ApiReviewConfiguration.class)).isEmpty();
		assertThat(context.getBean(AuthenticationOperations.class)).isInstanceOf(DefaultAuthenticationOperations.class);
		assertThat(context.getBean(AccountOperations.class)).isInstanceOf(AccountService.class);
		assertThat(context.getBeansOfType(ReviewAuthenticationOperations.class)).isEmpty();
		assertThat(context.getBeansOfType(ReviewAccountOperations.class)).isEmpty();
	}


	@Test
	void missingAccessMetadataDeniesEvenManager() throws Exception {
		mvc.perform(get("/api/v1/unclassified").with(user("manager").roles("BRANCH_MANAGER")))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
		mvc.perform(get("/api/v1/unclassified")).andExpect(status().isUnauthorized());
	}


	@Test
	void realApplicationWiringEnforcesRoles() throws Exception {
		mvc.perform(get("/api/v1/accounts")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/accounts").with(user("consultant").roles("CONSULTANT")))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/orders").with(user("manager").roles("BRANCH_MANAGER"))).andExpect(status().isOk());
	}

	@TestConfiguration(proxyBeanMethods = false)
	@RestController
	@Profile("api")
	static class UnclassifiedController {
		@GetMapping("/api/v1/unclassified")
		public String unclassified() {
			throw new AssertionError("Unclassified endpoint must never execute");
		}
	}
}
