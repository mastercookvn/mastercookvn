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
		"app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
		"app.demo.accounts.CUSTOMER=00000000-0000-0000-0000-000000000001"})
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
	private org.springframework.transaction.PlatformTransactionManager transactions;

	@MockitoBean
	private mastercookvn.mastercookvn.booking.BookingOperations bookingOperations;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ApplicationContext context;

	@Test
	void everyApplicationControllerIsProxiedAndHasExplicitAccessMetadata() {
		var controllers = context.getBeansWithAnnotation(RestController.class).values().stream()
				.filter(controller -> AopUtils.getTargetClass(controller).getPackageName()
						.startsWith("mastercookvn.mastercookvn."))
				.toList();
		assertThat(controllers).hasSize(15);
		controllers.forEach(controller -> {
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


	@Test
	void apiProfileServesSwaggerWithRealBearerMetadata() throws Exception {
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("MasterCookVN API"))
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
				.andExpect(jsonPath("$.paths['/api/v1/accounts'].get.security[0].bearerAuth").isArray())
				.andExpect(jsonPath("$.paths['/api/v1/accounts'].get.x-roles[0]").value("BRANCH_MANAGER"))
				.andExpect(jsonPath("$.paths['/api/v1/accounts'].get.x-implementation-status").doesNotExist());
		mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
		mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
		mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("../swagger-demo.js")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("../swagger-demo.css")));
		mvc.perform(get("/swagger-demo.js")).andExpect(status().isOk());
		mvc.perform(get("/swagger-demo.css")).andExpect(status().isOk());
		mvc.perform(get("/not-public")).andExpect(status().isUnauthorized());
	}


	@Test
	void demoLoginIsPublicAndUsesOnlyConfiguredAccounts() throws Exception {
		mvc.perform(get("/api/v1/demo/roles")).andExpect(status().isOk()).andExpect(jsonPath("$[0]").value("CUSTOMER"))
				.andExpect(jsonPath("$.length()").value(1));
		mvc.perform(post("/api/v1/demo/session/BRANCH_MANAGER")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DEMO_ROLE_NOT_CONFIGURED"));
		mvc.perform(post("/api/v1/demo/session/NOT_A_ROLE")).andExpect(status().isBadRequest());
		var id = java.util.UUID.fromString("00000000-0000-0000-0000-000000000001");
		var account = new mastercookvn.mastercookvn.accounts.Account();
		account.setStatus(mastercookvn.mastercookvn.accounts.Account.ACTIVE_STATUS);
		org.mockito.Mockito.when(accounts.findForUpdate(id)).thenReturn(java.util.Optional.of(account));
		org.mockito.Mockito.when(accounts.findRoleCodes(id))
				.thenReturn(java.util.Set.of(mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode.CUSTOMER));
		org.mockito.Mockito.when(tokens.issue(id))
				.thenReturn(new mastercookvn.mastercookvn.accounts.AccountDtos.LoginTokens("demo-access",
						mastercookvn.mastercookvn.accounts.AccountDtos.TokenType.Bearer, 900, "demo-refresh", null));
		mvc.perform(post("/api/v1/demo/session/CUSTOMER")).andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").value("demo-access"))
				.andExpect(jsonPath("$.refreshToken").value("demo-refresh"));
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/demo/session/{role}'].post.security").doesNotExist());
	}


	@Test
	void demoLoginRateLimitRejectsBeforeAccountOrTokenWork() throws Exception {
		org.mockito.Mockito.doThrow(new mastercookvn.mastercookvn.accounts.AuthenticationRateLimitedException(30))
				.when(rateLimits)
				.consume(mastercookvn.mastercookvn.accounts.AuthRateLimitService.Operation.LOGIN, "127.0.0.1", null);
		mvc.perform(post("/api/v1/demo/session/CUSTOMER")).andExpect(status().isTooManyRequests())
				.andExpect(header().string("Retry-After", "30"))
				.andExpect(jsonPath("$.code").value("AUTH_RATE_LIMITED"));
		org.mockito.Mockito.verifyNoInteractions(accounts, tokens);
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
