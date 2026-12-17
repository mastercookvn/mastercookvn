package mastercookvn.mastercookvn.api;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import mastercookvn.mastercookvn.accounts.AccountDtos.*;
import mastercookvn.mastercookvn.accounts.AccountLoginService;
import mastercookvn.mastercookvn.accounts.AccountRepository;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.accounts.TokenLifecycleService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccountContractParityTest {
	private static final String ACCOUNT_ID = "00000000-0000-0000-0000-000000000001";

	private static final Map<String, String> OPERATIONS = Map.ofEntries(
			Map.entry("POST /api/v1/auth/registrations", "registerCustomer"),
			Map.entry("POST /api/v1/auth/session", "signIn"), Map.entry("GET /api/v1/auth/session", "currentAccount"),
			Map.entry("PUT /api/v1/auth/password", "changePassword"),
			Map.entry("POST /api/v1/auth/refresh", "refreshAccess"),
			Map.entry("DELETE /api/v1/auth/session", "signOut"), Map.entry("GET /api/v1/accounts", "listAccounts"),
			Map.entry("POST /api/v1/accounts", "createInternalAccount"),
			Map.entry("GET /api/v1/accounts/{accountId}", "getAccount"),
			Map.entry("PUT /api/v1/accounts/{accountId}", "updateAccount"),
			Map.entry("PUT /api/v1/accounts/{accountId}/lock", "setAccountLock"),
			Map.entry("PUT /api/v1/accounts/{accountId}/password", "resetAccountPassword"),
			Map.entry("GET /api/v1/customers", "listCustomers"));

	@Test
	void profilesShareAllThirteenRouteDeclarationsAndMetadata() throws Exception {
		try (var api = context("api"); var review = context("api-review")) {
			Map<String, Method> actual = routes(api);
			assertThat(actual).containsExactlyInAnyOrderEntriesOf(routes(review));
			assertThat(actual.keySet()).containsExactlyInAnyOrderElementsOf(OPERATIONS.keySet());
			actual.forEach((route, method) -> {
				assertThat(method.getAnnotation(Operation.class).operationId()).as(route)
						.isEqualTo(OPERATIONS.get(route));
				ApiAccess access = method.getAnnotation(ApiAccess.class);
				assertThat(access).as(route).isNotNull();
				assertThat(access.rules()).isNotBlank();
				assertThat(method.getDeclaringClass().getSimpleName())
						.isEqualTo(route.contains("/auth/") ? "AuthenticationController" : "AccountController");
				for (var parameter : method.getParameters()) {
					if (parameter.isAnnotationPresent(RequestBody.class)) {
						assertThat(parameter.isAnnotationPresent(Valid.class)).as(method.toString()).isTrue();
					}
				}
			});
			Method registration = actual.get("POST /api/v1/auth/registrations");
			assertThat(registration.getReturnType()).isEqualTo(LoginTokens.class);
			assertThat(registration.getParameterTypes()).containsExactly(RegisterCustomer.class);
			assertThat(registration.getAnnotation(ResponseStatus.class).value().value()).isEqualTo(201);
			assertThat(actual.get("POST /api/v1/auth/session").getParameterTypes()).containsExactly(SignIn.class);
			assertThat(actual.get("POST /api/v1/auth/refresh").getParameterTypes())
					.containsExactly(RefreshCredentials.class);
			assertThat(actual.get("DELETE /api/v1/auth/session").getParameterTypes())
					.containsExactly(RefreshCredentials.class);
			assertThat(actual.get("PUT /api/v1/auth/password").getParameterTypes())
					.containsExactly(ChangePassword.class);
			assertThat(actual.get("GET /api/v1/auth/session").getReturnType()).isEqualTo(AccountView.class);
			assertThat(Set.of(actual.get("GET /api/v1/auth/session").getAnnotation(ApiAccess.class).value()))
					.containsExactlyInAnyOrder(ApiTypes.Role.CUSTOMER, ApiTypes.Role.CONSULTANT,
							ApiTypes.Role.ACCOUNTANT, ApiTypes.Role.STOREKEEPER, ApiTypes.Role.HR_MANAGER);
			assertThat(actual.get("POST /api/v1/auth/session").getAnnotation(ApiAccess.class).value()).isEmpty();
			assertThat(actual.get("POST /api/v1/auth/registrations").getAnnotation(ApiAccess.class).value()).isEmpty();
			for (var entry : actual.entrySet()) {
				ApiAccess access = entry.getValue().getAnnotation(ApiAccess.class);
				assertThat(access.owner()).as(entry.getKey()).isFalse();
				if (entry.getKey().contains("/accounts")) {
					assertThat(access.value()).as(entry.getKey()).containsExactly(ApiTypes.Role.BRANCH_MANAGER);
				}
			}
			assertThat(actual.get("GET /api/v1/customers").getAnnotation(ApiAccess.class).value())
					.containsExactly(ApiTypes.Role.CONSULTANT);
			assertThat(actual.get("PUT /api/v1/auth/password").getAnnotation(ApiAccess.class).value())
					.containsExactly(actual.get("GET /api/v1/auth/session").getAnnotation(ApiAccess.class).value());
			assertThat(actual.get("POST /api/v1/auth/refresh").getAnnotation(ApiAccess.class).value()).isEmpty();
			assertThat(actual.get("DELETE /api/v1/auth/session").getAnnotation(ApiAccess.class).value()).isEmpty();
		}
	}


	@Test
	void everyValidReviewOperationReturnsExplicit501AndValidationStillRuns() throws Exception {
		try (var context = context("api-review")) {
			var mvc = MockMvcBuilders.webAppContextSetup(context).build();
			Map<String, String> bodies = Map.ofEntries(
					Map.entry("registerCustomer",
							"{\"name\":\"Review\",\"phone\":\"0901234567\",\"password\":\"review\"}"),
					Map.entry("signIn", "{\"phone\":\"0901234567\",\"password\":\"review\"}"),
					Map.entry("changePassword", "{\"currentPassword\":\"old\",\"newPassword\":\"new\"}"),
					Map.entry("refreshAccess", "{\"refreshToken\":\"review\"}"),
					Map.entry("signOut", "{\"refreshToken\":\"review\"}"),
					Map.entry("createInternalAccount",
							"{\"displayName\":\"Review\",\"phone\":\"0901234567\",\"temporaryPassword\":\"review\",\"roles\":[\"CONSULTANT\"]}"),
					Map.entry("updateAccount",
							"{\"displayName\":\"Review\",\"phone\":\"0901234567\",\"roles\":[\"CONSULTANT\"]}"),
					Map.entry("setAccountLock", "{\"locked\":true}"),
					Map.entry("resetAccountPassword", "{\"temporaryPassword\":\"review\"}"));
			for (var entry : OPERATIONS.entrySet()) {
				String[] route = entry.getKey().split(" ", 2);
				var request = request(org.springframework.http.HttpMethod.valueOf(route[0]),
						route[1].replace("{accountId}", ACCOUNT_ID));
				if (bodies.containsKey(entry.getValue())) {
					request.contentType("application/json").content(bodies.get(entry.getValue()));
				}
				mvc.perform(request).andExpect(status().isNotImplemented())
						.andExpect(jsonPath("$.code").value("NOT_IMPLEMENTED"));
			}
			mvc.perform(post("/api/v1/auth/registrations").contentType("application/json").content("{}"))
					.andExpect(status().isBadRequest());
			mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{}"))
					.andExpect(status().isBadRequest());
			mvc.perform(get("/api/v1/accounts").param("size", "101")).andExpect(status().isBadRequest());
			assertThat(context.getBeansOfType(javax.sql.DataSource.class)).isEmpty();
			assertThat(context.getBeansOfType(AccountLoginService.class)).isEmpty();
			assertThat(context.getBeansOfType(TokenLifecycleService.class)).isEmpty();
		}
	}


	private AnnotationConfigWebApplicationContext context(String profile) throws Exception {
		var context = new AnnotationConfigWebApplicationContext();
		context.setServletContext(new MockServletContext());
		context.getEnvironment().setActiveProfiles(profile);
		context.register(MvcConfiguration.class, ApiExceptionHandler.class);
		for (String type : new String[]{"AuthenticationController", "AccountController",
				"DefaultAuthenticationOperations", "AccountSelfService", "ReviewAuthenticationOperations",
				"AccountService", "ReviewAccountOperations"}) {
			context.register(Class.forName("mastercookvn.mastercookvn.accounts." + type));
		}
		context.refresh();
		return context;
	}


	private Map<String, Method> routes(AnnotationConfigWebApplicationContext context) {
		Map<String, Method> result = new TreeMap<>();
		context.getBean(RequestMappingHandlerMapping.class).getHandlerMethods().forEach((mapping, handler) -> {
			for (String path : mapping.getPatternValues()) {
				for (var verb : mapping.getMethodsCondition().getMethods()) {
					assertThat(result.put(verb + " " + path, handler.getMethod())).isNull();
				}
			}
		});
		return result;
	}

	@TestConfiguration(proxyBeanMethods = false)
	@EnableWebMvc
	static class MvcConfiguration {
		@Bean
		@Profile("api")
		AccountLoginService login() {
			return mock(AccountLoginService.class);
		}


		@Bean
		@Profile("api")
		TokenLifecycleService tokens() {
			return mock(TokenLifecycleService.class);
		}


		@Bean
		@Profile("api")
		CurrentAccount actor() {
			return mock(CurrentAccount.class);
		}


		@Bean
		@Profile("api")
		mastercookvn.mastercookvn.accounts.AccountRegistrationService registration() {
			return mock(mastercookvn.mastercookvn.accounts.AccountRegistrationService.class);
		}


		@Bean
		@Profile("api")
		mastercookvn.mastercookvn.accounts.AccountPasswordService passwords() {
			return mock(mastercookvn.mastercookvn.accounts.AccountPasswordService.class);
		}
	}
}
