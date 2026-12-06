package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.Set;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.security.JwtAccessTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

class TokenLifecycleServiceTest {
	private final UUID accountId = UUID.randomUUID();

	private final UUID sessionId = UUID.randomUUID();

	private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T00:00:00Z"), ZoneOffset.UTC);

	private final RefreshSessionRepository sessions = mock(RefreshSessionRepository.class);

	private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);

	private final AccountRepository accounts = mock(AccountRepository.class);

	private final JwtAccessTokens access = mock(JwtAccessTokens.class);

	private final TokenLifecycleService service = new TokenLifecycleService(sessions, tokens, accounts, access, clock);

	private Account account;

	private RefreshSession session;

	private RefreshToken token;

	@BeforeEach
	void setUp() {
		account = spy(new Account());
		doReturn(accountId).when(account).getId();
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findById(accountId)).thenReturn(java.util.Optional.of(account));
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		when(access.issue(accountId, sessionId)).thenReturn("signed-access");
		session = spy(new RefreshSession());
		doReturn(sessionId).when(session).getId();
		session.setAccount(account);
		session.setExpiresAt(OffsetDateTime.now(clock).plusDays(30));
		when(sessions.findForRotation(sessionId)).thenReturn(java.util.Optional.of(session));
		when(sessions.findById(sessionId)).thenReturn(java.util.Optional.of(session));
		token = new RefreshToken();
		token.setSession(session);
		when(tokens.findSessionId(anyString())).thenReturn(java.util.Optional.of(sessionId));
		when(tokens.findByTokenHash(anyString())).thenReturn(java.util.Optional.of(token));
	}


	@Test
	void loginStoresOnlyAHashAndReturnsRandomRefreshCredential() {
		when(sessions.save(any())).thenAnswer(invocation -> {
			RefreshSession saved = spy((RefreshSession) invocation.getArgument(0));
			doReturn(sessionId).when(saved).getId();
			return saved;
		});
		var response = service.issue(accountId);
		var saved = ArgumentCaptor.forClass(RefreshToken.class);
		verify(tokens).save(saved.capture());
		assertThat(response.refreshToken()).matches("[A-Za-z0-9_-]{43}");
		assertThat(saved.getValue().getTokenHash()).matches("[a-f0-9]{64}").isNotEqualTo(response.refreshToken());
		assertThat(response.accessToken()).isEqualTo("signed-access");
		assertThat(response.expiresIn()).isEqualTo(900);
	}


	@Test
	void refreshConsumesOldTokenAndCreatesADifferentReplacementWithoutExtendingFamilyExpiry() {
		var expiry = session.getExpiresAt();
		var response = service.refresh(new RefreshCredentials("old-token"));
		assertThat(token.getConsumedAt()).isEqualTo(OffsetDateTime.now(clock));
		assertThat(response.refreshToken()).isNotEqualTo("old-token");
		assertThat(session.getExpiresAt()).isEqualTo(expiry);
		verify(tokens).save(token);
		verify(tokens, times(2)).save(any());
	}


	@Test
	void replayRevokesTheEntireFamilyBeforeReturningTypedFailure() {
		token.setConsumedAt(OffsetDateTime.now(clock).minusMinutes(1));
		assertThatThrownBy(() -> service.refresh(new RefreshCredentials("used-token")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		assertThat(session.getRevokedAt()).isEqualTo(OffsetDateTime.now(clock));
		verify(sessions).save(session);
		verifyNoInteractions(access);
	}


	@Test
	void expiredOrRevokedFamiliesCannotRefresh() {
		session.setExpiresAt(OffsetDateTime.now(clock));
		assertThatThrownBy(() -> service.refresh(new RefreshCredentials("old-token")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		session.setExpiresAt(OffsetDateTime.now(clock).plusDays(1));
		assertThatThrownBy(() -> service.refresh(new RefreshCredentials("old-token")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		verifyNoInteractions(access);
	}


	@Test
	void lockingAccountRevokesItsRefreshFamilyAndRejectsAccess() {
		account.setStatus(Account.LOCKED_STATUS);
		assertThatThrownBy(() -> service.refresh(new RefreshCredentials("old-token")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		assertThat(session.getRevokedAt()).isNotNull();
		assertThatThrownBy(() -> service.authenticate(accountId, sessionId))
				.isInstanceOf(BadCredentialsException.class);
	}


	@Test
	void accessUsesCurrentDatabaseRolesAndRequiresMatchingLiveFamily() {
		assertThat(service.authenticate(accountId, sessionId).roles())
				.containsExactly(mastercookvn.mastercookvn.api.ApiTypes.Role.CONSULTANT);
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));
		assertThat(service.authenticate(accountId, sessionId).roles())
				.containsExactly(mastercookvn.mastercookvn.api.ApiTypes.Role.CUSTOMER);
		assertThatThrownBy(() -> service.authenticate(UUID.randomUUID(), sessionId))
				.isInstanceOf(BadCredentialsException.class);
		service.revoke(new RefreshCredentials("old-token"));
		assertThatThrownBy(() -> service.authenticate(accountId, sessionId))
				.isInstanceOf(BadCredentialsException.class);
	}


	@Test
	void unknownRefreshFailsAndUnknownLogoutIsIdempotent() {
		when(tokens.findSessionId(anyString())).thenReturn(java.util.Optional.empty());
		assertThatThrownBy(() -> service.refresh(new RefreshCredentials("unknown")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		service.revoke(new RefreshCredentials("unknown"));
		verify(sessions, never()).save(any());
	}
}
