package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.api.CorsConfiguration;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.security.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@WebMvcTest(value = AuthenticationController.class, properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import({ApiSecurityConfiguration.class, LoginConfiguration.class, JwtConfiguration.class, JwtAccessTokens.class,
		CurrentAccountJwtConverter.class, CorsConfiguration.class, ApiExceptionHandler.class,
		DefaultAuthenticationOperations.class, SecurityCurrentAccount.class, AccountLoginService.class,
		LoginFailurePolicy.class, AccountSelfService.class})
@ActiveProfiles("api")
class CurrentAccountFlowTest {
	@MockitoBean
	AuthRateLimitService rateLimits;

	private final UUID accountId = UUID.randomUUID();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JwtAccessTokens jwt;

	@Autowired
	private JsonMapper mapper;

	@Autowired
	private AccountLoginService login;

	@MockitoBean
	private mastercookvn.mastercookvn.settings.BusinessSettingsRepository settings;

	@MockitoBean
	private AccountRegistrationService registration;

	@MockitoBean
	private AccountPasswordService passwords;

	@MockitoBean
	private TokenLifecycleService tokens;

	@MockitoBean
	private AccountRepository accounts;

	private Account account;

	private String access;

	@BeforeEach
	void setUp() {
		account = spy(new Account());
		doReturn(accountId).when(account).getId();
		account.setDisplayName("Tên hiện tại");
		account.setPhone("0901234567");
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash("secret-hash");
		account.setFailedLoginAttempts(3);
		when(accounts.findById(accountId)).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT, RoleCode.ACCOUNTANT));
		var authenticated = mock(AccountDtos.AccountView.class);
		when(authenticated.id()).thenReturn(accountId);
		when(authenticated.roles()).thenReturn(Set.of(Role.CUSTOMER));
		when(tokens.authenticate(eq(accountId), any())).thenReturn(authenticated);
		access = jwt.issue(accountId, UUID.randomUUID());
	}


	@Test
	void anonymousCannotReadAnAccount() throws Exception {
		mvc.perform(get("/api/v1/auth/session")).andExpect(status().isUnauthorized());
		verifyNoInteractions(accounts, tokens);
	}


	@Test
	void verifiedBearerSelectsOnlyItsAccountDespiteForgedClientIds() throws Exception {
		UUID other = UUID.randomUUID();
		var response = mvc
				.perform(get("/api/v1/auth/session").header("Authorization", "Bearer " + access)
						.header("X-Account-Id", other.toString()).param("accountId", other.toString())
						.contentType("application/json").content("{\"accountId\":\"" + other + "\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(accountId.toString()))
				.andExpect(jsonPath("$.displayName").value("Tên hiện tại"))
				.andExpect(jsonPath("$.phone").value("0901234567")).andExpect(jsonPath("$.locked").value(false))
				.andExpect(header().string("Cache-Control", containsString("no-store")))
				.andExpect(header().doesNotExist("Set-Cookie")).andReturn();
		var body = mapper.readTree(response.getResponse().getContentAsString());
		assertThat(body.properties()).extracting(java.util.Map.Entry::getKey).containsExactlyInAnyOrder("id",
				"displayName", "phone", "roles", "locked", "customerId", "staffId");
		assertThat(body.path("roles")).extracting(node -> node.asString()).containsExactlyInAnyOrder("CONSULTANT",
				"ACCOUNTANT");
		verify(accounts).findById(accountId);
		verify(accounts, never()).findById(other);
		verify(tokens, never()).issue(any());
		assertThat(response.getRequest().getSession(false)).isNull();
	}


	@Test
	void changesAfterBearerValidationStillRequireAnActiveAccountWithRoles() throws Exception {
		for (String status : new String[]{Account.LOCKED_STATUS, "UNKNOWN"}) {
			account.setStatus(status);
			mvc.perform(get("/api/v1/auth/session").header("Authorization", "Bearer " + access))
					.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
		}
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of());
		mvc.perform(get("/api/v1/auth/session").header("Authorization", "Bearer " + access))
				.andExpect(status().isUnauthorized());
		when(accounts.findById(accountId)).thenReturn(Optional.empty());
		mvc.perform(get("/api/v1/auth/session").header("Authorization", "Bearer " + access))
				.andExpect(status().isUnauthorized());
		verify(tokens, never()).issue(any());
	}


	@Test
	void databaseFailureIsSafe500RatherThanMissingAccount401() throws Exception {
		when(accounts.findById(accountId)).thenThrow(new IllegalStateException("secret database details"));
		mvc.perform(get("/api/v1/auth/session").header("Authorization", "Bearer " + access))
				.andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.errorId").isNotEmpty())
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("secret database details"))));
	}
}
