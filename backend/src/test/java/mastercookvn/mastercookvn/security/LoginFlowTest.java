package mastercookvn.mastercookvn.security;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos.*;
import mastercookvn.mastercookvn.accounts.AccountLoginService;
import mastercookvn.mastercookvn.accounts.AccountRepository;
import mastercookvn.mastercookvn.accounts.AccountRegistrationService;
import mastercookvn.mastercookvn.accounts.InvalidCredentialsException;
import mastercookvn.mastercookvn.accounts.InvalidRefreshTokenException;
import mastercookvn.mastercookvn.accounts.AuthenticationController;
import mastercookvn.mastercookvn.accounts.DefaultAuthenticationOperations;
import mastercookvn.mastercookvn.accounts.TokenLifecycleService;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.api.CorsConfiguration;
import mastercookvn.mastercookvn.settings.SettingsController;
import mastercookvn.mastercookvn.settings.SettingsOperations;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@WebMvcTest(value = {AuthenticationController.class,
		SettingsController.class}, properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import({ApiSecurityConfiguration.class, LoginConfiguration.class, JwtConfiguration.class, JwtAccessTokens.class,
		CurrentAccountJwtConverter.class, CorsConfiguration.class, ApiExceptionHandler.class,
		DefaultAuthenticationOperations.class, SecurityCurrentAccount.class,
		mastercookvn.mastercookvn.accounts.AccountSelfService.class})
@ActiveProfiles("api")
class LoginFlowTest {
	@MockitoBean
	private SettingsOperations settings;

	@MockitoBean
	mastercookvn.mastercookvn.accounts.AuthRateLimitService rateLimits;

	private static final String CREDENTIALS = """
			{"phone":"0901234567","password":"correct"}
			""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JsonMapper mapper;

	@Autowired
	private JwtAccessTokens jwt;

	@MockitoBean
	private AccountLoginService login;

	@MockitoBean
	private TokenLifecycleService lifecycle;

	@MockitoBean
	private AccountRepository accounts;

	@MockitoBean
	private AccountRegistrationService registration;

	@MockitoBean
	private mastercookvn.mastercookvn.accounts.AccountPasswordService passwords;

	@Test
	void exhaustedBudgetStopsBeforeBearerValidationAndCredentialWork() throws Exception {
		doThrow(new mastercookvn.mastercookvn.accounts.AuthenticationRateLimitedException(12)).when(rateLimits)
				.consume(any(), any(), any());
		mvc.perform(post("/api/v1/auth/session").header("Authorization", "Bearer malformed")
				.contentType("application/json").content(CREDENTIALS)).andExpect(status().isTooManyRequests())
				.andExpect(header().string("Retry-After", "12"))
				.andExpect(jsonPath("$.code").value("AUTH_RATE_LIMITED"));
		verifyNoInteractions(login, lifecycle);
		verify(rateLimits, never()).consumeLoginPhone(any());
	}


	@Test
	void registrationFailuresKeepTypedSafeErrorsAndNeverIssueTokens() throws Exception {
		String payload = """
				{"name":"Khách","phone":"0901234567","password":"password"}
				""";
		var failures = java.util.List.of(new mastercookvn.mastercookvn.accounts.AccountPhoneConflictException(),
				new mastercookvn.mastercookvn.accounts.CustomerProfileConflictException(),
				new mastercookvn.mastercookvn.accounts.PasswordPolicyViolationException());
		for (var failure : failures) {
			doThrow(failure).when(registration).register(any());
			mvc.perform(post("/api/v1/auth/registrations").contentType("application/json").content(payload))
					.andExpect(status().is(
							failure.kind() == mastercookvn.mastercookvn.application.ApplicationException.Kind.CONFLICT
									? 409
									: 400))
					.andExpect(jsonPath("$.code").value(failure.code()))
					.andExpect(header().string("Cache-Control", containsString("no-store")));
		}
		doThrow(new IllegalStateException("secret SQL or signing key")).when(registration).register(any());
		mvc.perform(post("/api/v1/auth/registrations").contentType("application/json").content(payload))
				.andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.errorId").isNotEmpty())
				.andExpect(content().string(not(containsString("secret"))));
		verify(lifecycle, never()).issue(any());
	}


	@Test
	void registrationReturnsLoginTokensAndRejectsAuthenticatedCallers() throws Exception {
		var account = account(Role.CUSTOMER);
		var input = new RegisterCustomer("Khách", "0901234567", " password ");
		when(registration.register(input)).thenReturn(account.id());
		when(lifecycle.issue(account.id()))
				.thenReturn(new LoginTokens("access", TokenType.Bearer, 900, "refresh", account));
		String payload = """
				{"name":"Khách","phone":"0901234567","password":" password ","roles":["BRANCH_MANAGER"],"customerId":"forged"}
				""";
		mvc.perform(post("/api/v1/auth/registrations").contentType("application/json").content(payload))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.accessToken").value("access"))
				.andExpect(jsonPath("$.refreshToken").value("refresh"))
				.andExpect(jsonPath("$.account.roles[0]").value("CUSTOMER"))
				.andExpect(header().string("Cache-Control", containsString("no-store")))
				.andExpect(header().doesNotExist("Set-Cookie"));
		verify(registration).register(input);
		clearInvocations(registration, lifecycle);
		String access = jwt.issue(account.id(), UUID.randomUUID());
		when(lifecycle.authenticate(eq(account.id()), any())).thenReturn(account);
		mvc.perform(post("/api/v1/auth/registrations").header("Authorization", "Bearer " + access)
				.contentType("application/json").content(payload)).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ALREADY_AUTHENTICATED"));
		verifyNoInteractions(registration);
		verify(lifecycle, never()).issue(any());
	}


	@Test
	void loginReturnsTokensWithoutCookiesOrSessionAndBearerReachesProtectedEndpoint() throws Exception {
		var account = account(Role.BRANCH_MANAGER);
		String access = jwt.issue(account.id(), UUID.randomUUID());
		when(login.authenticate(any())).thenReturn(account);
		when(lifecycle.issue(account.id()))
				.thenReturn(new LoginTokens(access, TokenType.Bearer, 900, "refresh", account));
		when(lifecycle.authenticate(eq(account.id()), any())).thenReturn(account);
		var result = mvc.perform(post("/api/v1/auth/session").contentType("application/json").content(CREDENTIALS))
				.andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").value(access))
				.andExpect(jsonPath("$.refreshToken").value("refresh")).andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(jsonPath("$.account.roles[0]").value("BRANCH_MANAGER"))
				.andExpect(jsonPath("$.account.passwordHash").doesNotExist())
				.andExpect(header().string("Cache-Control", containsString("no-store")))
				.andExpect(header().doesNotExist("Set-Cookie")).andReturn();
		assertThat(result.getRequest().getSession(false)).isNull();
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer " + access))
				.andExpect(status().isOk());
		mvc.perform(get("/api/v1/business-settings")).andExpect(status().isUnauthorized());
	}


	@Test
	void currentRolesAndStatusAreCheckedOnEveryBearerRequest() throws Exception {
		var manager = account(Role.BRANCH_MANAGER);
		String access = jwt.issue(manager.id(), UUID.randomUUID());
		when(lifecycle.authenticate(eq(manager.id()), any())).thenReturn(manager);
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer " + access))
				.andExpect(status().isOk());
		when(lifecycle.authenticate(eq(manager.id()), any())).thenReturn(
				new AccountView(manager.id(), "Khách", manager.phone(), Set.of(Role.CUSTOMER), false, null, null));
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer " + access))
				.andExpect(status().isForbidden());
		when(lifecycle.authenticate(eq(manager.id()), any())).thenThrow(new BadCredentialsException("secret"));
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer " + access))
				.andExpect(status().isUnauthorized()).andExpect(content().string(not(containsString("secret"))));
	}


	@Test
	void invalidBearerIsRejectedBeforeAccountLookup() throws Exception {
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer invalid"))
				.andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"))
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
		verifyNoInteractions(lifecycle);
	}


	@Test
	void sessionCookieAndUrlTokenCannotAuthenticate() throws Exception {
		mvc.perform(get("/api/v1/business-settings").cookie(new jakarta.servlet.http.Cookie("JSESSIONID", "old")))
				.andExpect(status().isUnauthorized());
		var oldSession = new org.springframework.mock.web.MockHttpSession();
		var oldAuthentication = org.springframework.security.authentication.UsernamePasswordAuthenticationToken
				.authenticated(new AccountPrincipal(UUID.randomUUID()), null, java.util.List.of(
						new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_BRANCH_MANAGER")));
		oldSession.setAttribute("SPRING_SECURITY_CONTEXT",
				new org.springframework.security.core.context.SecurityContextImpl(oldAuthentication));
		mvc.perform(get("/api/v1/business-settings").session(oldSession)).andExpect(status().isUnauthorized());
		mvc.perform(
				get("/api/v1/business-settings").param("access_token", jwt.issue(UUID.randomUUID(), UUID.randomUUID())))
				.andExpect(status().isUnauthorized());
		verifyNoInteractions(lifecycle);
	}


	@Test
	void databaseFailureIsSafeServerErrorNotInvalidCredentials() throws Exception {
		String access = jwt.issue(UUID.randomUUID(), UUID.randomUUID());
		when(lifecycle.authenticate(any(), any())).thenThrow(new IllegalStateException("secret database"));
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer " + access))
				.andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.errorId").isNotEmpty())
				.andExpect(content().string(not(containsString("secret database"))));
	}


	@Test
	void failedLoginDoesNotIssueTokens() throws Exception {
		when(login.authenticate(any())).thenThrow(new InvalidCredentialsException());
		mvc.perform(post("/api/v1/auth/session").contentType("application/json").content(CREDENTIALS))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(header().doesNotExist("Set-Cookie"));
		verifyNoInteractions(lifecycle);
	}


	@Test
	void malformedCredentialsFailBeforeService() throws Exception {
		mvc.perform(post("/api/v1/auth/session").contentType("application/json").content("{\"phone\":\"0901234567\"}"))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(login, lifecycle);
	}


	@Test
	void invalidRefreshStillReturnsItsTypedUnauthorizedError() throws Exception {
		when(lifecycle.refresh(any())).thenThrow(new InvalidRefreshTokenException());
		mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("""
				{"refreshToken":"invalid"}
				""")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"))
				.andExpect(header().string("Cache-Control", containsString("no-store")));
	}


	@Test
	void passwordChangeDelegatesUsingTheAuthenticatedAccount() throws Exception {
		var account = account(Role.CUSTOMER);
		String access = jwt.issue(account.id(), UUID.randomUUID());
		when(lifecycle.authenticate(eq(account.id()), any())).thenReturn(account);
		mvc.perform(put("/api/v1/auth/password").header("Authorization", "Bearer " + access)
				.contentType("application/json").content("""
						{"currentPassword":"old","newPassword":"new"}
						""")).andExpect(status().isNoContent());
		verify(passwords).change(account.id(), new ChangePassword("old", "new"));
		verifyNoInteractions(login);
	}


	@Test
	void refreshAndLogoutUseExplicitJsonWithoutAccessToken() throws Exception {
		var account = account(Role.CUSTOMER);
		var response = new LoginTokens("new-access", TokenType.Bearer, 900, "new-refresh", account);
		when(lifecycle.refresh(new RefreshCredentials("old-refresh"))).thenReturn(response);
		mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("""
				{"refreshToken":"old-refresh"}
				""")).andExpect(status().isOk()).andExpect(jsonPath("$.refreshToken").value("new-refresh"))
				.andExpect(header().string("Cache-Control", containsString("no-store")));
		mvc.perform(delete("/api/v1/auth/session").contentType("application/json").content("""
				{"refreshToken":"new-refresh"}
				""")).andExpect(status().isNoContent()).andExpect(header().doesNotExist("Set-Cookie"));
		verify(lifecycle).revoke(new RefreshCredentials("new-refresh"));
		mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{}"))
				.andExpect(status().isBadRequest());
	}


	@Test
	void encodedCredentialPathsCannotBypassTheBudget() throws Exception {
		org.mockito.Mockito.doThrow(new mastercookvn.mastercookvn.accounts.AuthenticationRateLimitedException(12))
				.when(rateLimits).consume(any(), any(), any());
		for (String route : new String[]{"POST /api/v1/auth/%73ession", "POST /api/v1/auth/%72egistrations",
				"POST /api/v1/auth/%72efresh", "DELETE /api/v1/auth/%73ession"}) {
			String[] parts = route.split(" ");
			mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
					.request(org.springframework.http.HttpMethod.valueOf(parts[0]), java.net.URI.create(parts[1]))
					.contentType("application/json").content("{}")).andExpect(status().isTooManyRequests())
					.andExpect(jsonPath("$.code").value("AUTH_RATE_LIMITED"));
		}
		verifyNoInteractions(login, lifecycle);
	}


	@Test
	void declaredNonUtf8JsonCannotSkipThePhoneBudgetAndReachLogin() throws Exception {
		byte[] body = "{\"phone\":\"0901234567\",\"password\":\"é\"}"
				.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
		mvc.perform(post("/api/v1/auth/session").contentType("application/json;charset=ISO-8859-1").content(body))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("UNSUPPORTED_AUTH_ENCODING"));
		verifyNoInteractions(login, lifecycle);
	}


	private AccountView account(Role role) {
		return new AccountView(UUID.randomUUID(), "Thử nghiệm", "0901234567", Set.of(role), false, null, null);
	}
}
