package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.CorsConfiguration;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.security.*;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = AuthenticationController.class, properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import({ApiSecurityConfiguration.class, LoginConfiguration.class, JwtConfiguration.class, JwtAccessTokens.class,
		CurrentAccountJwtConverter.class, CorsConfiguration.class, ApiExceptionHandler.class,
		DefaultAuthenticationOperations.class, SecurityCurrentAccount.class, AccountLoginService.class,
		AccountPasswordService.class, TokenLifecycleService.class, LoginFailurePolicy.class,
		RefreshCredentialStore.class, AccountSelfService.class, RefreshFamilyRevocation.class})
@ActiveProfiles("api")
class AccountPasswordFlowTest {
	@MockitoBean
	AuthRateLimitService rateLimits;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private PasswordEncoder passwords;

	@Autowired
	private JwtAccessTokens jwt;

	@Autowired
	private Clock clock;

	@MockitoBean
	private AccountRepository accounts;

	@MockitoBean
	private RefreshSessionRepository sessions;

	@MockitoBean
	private RefreshTokenRepository tokens;

	@MockitoBean
	private BusinessSettingsRepository settings;

	@MockitoBean
	private AccountRegistrationService registration;

	@MockitoBean
	private AccountSecurityAudit audit;

	private final UUID accountId = UUID.randomUUID();

	private final UUID laptopId = UUID.randomUUID();

	private final UUID phoneId = UUID.randomUUID();

	private Account account;

	private RefreshSession laptop;

	private RefreshSession phone;

	private String access;

	@BeforeEach
	void setUp() {
		account = spy(new Account());
		doReturn(accountId).when(account).getId();
		account.setPhone("0901234567");
		account.setDisplayName("Khách");
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash(passwords.encode("old"));
		account.setFailedLoginAttempts(2);
		laptop = family(laptopId);
		phone = family(phoneId);
		RefreshToken token = new RefreshToken();
		token.setSession(laptop);
		when(accounts.findById(accountId)).thenReturn(Optional.of(account));
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		when(accounts.findForLogin(account.getPhone())).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));
		when(sessions.findById(laptopId)).thenReturn(Optional.of(laptop));
		when(sessions.findById(phoneId)).thenReturn(Optional.of(phone));
		when(sessions.findForRotation(laptopId)).thenReturn(Optional.of(laptop));
		when(sessions.findAllForRevocation(accountId)).thenReturn(List.of(laptop, phone));
		when(tokens.findAccountId(anyString())).thenReturn(Optional.of(accountId));
		when(tokens.findSessionId(anyString())).thenReturn(Optional.of(laptopId));
		when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));
		when(settings.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(any()))
				.thenReturn(Optional.empty());
		access = jwt.issue(accountId, laptopId);
	}


	@Test
	void passwordChangeRevokesBothDevicesAndRequiresANewLogin() throws Exception {
		String otherAccess = jwt.issue(accountId, phoneId);
		UUID forged = UUID.randomUUID();
		mvc.perform(
				put("/api/v1/auth/password").header("Authorization", "Bearer " + access).header("X-Account-Id", forged)
						.param("accountId", forged.toString()).contentType("application/json").content("""
								{"currentPassword":"old","newPassword":" new-password ","accountId":"%s"}
								""".formatted(forged)))
				.andExpect(status().isNoContent()).andExpect(content().string(""))
				.andExpect(header().string("Cache-Control", containsString("no-store")))
				.andExpect(header().doesNotExist("Set-Cookie"));
		assertThat(passwords.matches(" new-password ", account.getPasswordHash())).isTrue();
		assertThat(passwords.matches("new-password", account.getPasswordHash())).isFalse();
		assertThat(passwords.matches("old", account.getPasswordHash())).isFalse();
		assertThat(account.getFailedLoginAttempts()).isZero();
		assertThat(laptop.getRevokedAt()).isNotNull();
		assertThat(phone.getRevokedAt()).isNotNull();
		for (String token : List.of(access, otherAccess)) {
			mvc.perform(get("/api/v1/auth/session").header("Authorization", "Bearer " + token))
					.andExpect(status().isUnauthorized());
		}
		mvc.perform(post("/api/v1/auth/refresh").contentType("application/json")
				.content("{\"refreshToken\":\"old-refresh\"}")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
		mvc.perform(post("/api/v1/auth/session").contentType("application/json")
				.content("{\"phone\":\"0901234567\",\"password\":\"old\"}")).andExpect(status().isUnauthorized());
		RefreshSession newLogin = family(UUID.randomUUID());
		when(sessions.save(any())).thenReturn(newLogin);
		mvc.perform(post("/api/v1/auth/session").contentType("application/json")
				.content("{\"phone\":\"0901234567\",\"password\":\" new-password \"}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty()).andExpect(jsonPath("$.refreshToken").isNotEmpty());
		verify(accounts, never()).findForUpdate(forged);
		verify(audit).record(accountId, accountId, AccountSecurityAudit.Action.CHANGE_PASSWORD);
	}


	@Test
	void incorrectCurrentPasswordReturnsSafe400WithoutChangingAccountOrFamilies() throws Exception {
		String hash = account.getPasswordHash();
		mvc.perform(
				put("/api/v1/auth/password").header("Authorization", "Bearer " + access).contentType("application/json")
						.content("{\"currentPassword\":\"wrong-secret\",\"newPassword\":\"new-password\"}"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_MISMATCH"))
				.andExpect(content().string(not(containsString("wrong-secret"))))
				.andExpect(header().string("Cache-Control", containsString("no-store")));
		assertThat(account.getPasswordHash()).isEqualTo(hash);
		assertThat(account.getFailedLoginAttempts()).isEqualTo(2);
		assertThat(laptop.getRevokedAt()).isNull();
		assertThat(phone.getRevokedAt()).isNull();
		verify(accounts, never()).save(any());
		verifyNoInteractions(audit);
	}


	@Test
	void anonymousAndMalformedRequestsNeverReachPasswordWrites() throws Exception {
		mvc.perform(put("/api/v1/auth/password").contentType("application/json")
				.content("{\"currentPassword\":\"old\",\"newPassword\":\"new-password\"}"))
				.andExpect(status().isUnauthorized());
		mvc.perform(put("/api/v1/auth/password").header("Authorization", "Bearer " + access)
				.contentType("application/json").content("{\"currentPassword\":\"old\"}"))
				.andExpect(status().isBadRequest());
		verify(accounts, never()).findForUpdate(any());
		verifyNoInteractions(audit);
	}


	private RefreshSession family(UUID id) {
		RefreshSession family = spy(new RefreshSession());
		doReturn(id).when(family).getId();
		family.setAccount(account);
		family.setExpiresAt(OffsetDateTime.now(clock).plusDays(30));
		return family;
	}
}
