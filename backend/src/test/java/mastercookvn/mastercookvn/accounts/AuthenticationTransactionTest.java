package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.security.JwtAccessTokens;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.SmartTransactionObject;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthenticationTransactionTest {
	private final UUID accountId = UUID.randomUUID();

	private final UUID sessionId = UUID.randomUUID();

	private final Clock clock = Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC);

	private final AccountRepository accounts = mock(AccountRepository.class);

	private final RefreshSessionRepository sessions = mock(RefreshSessionRepository.class);

	private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);

	private final JwtAccessTokens access = mock(JwtAccessTokens.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final BusinessSettingsRepository settings = mock(BusinessSettingsRepository.class);

	private final RecordingTransactions transactions = new RecordingTransactions();

	private final AtomicReference<Object> credentialTransaction = new AtomicReference<>();

	private Account account;

	private RefreshSession session;

	private RefreshToken token;

	private TokenLifecycleService lifecycle;

	private AuthenticationOperations operations;

	private final CustomerRepository customers = mock(CustomerRepository.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private final CurrentAccount actor = mock(CurrentAccount.class);

	@BeforeEach
	void setUp() {
		account = spy(new Account());
		doReturn(accountId).when(account).getId();
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash("stored-hash");
		when(accounts.findById(accountId)).thenReturn(Optional.of(account));
		when(accounts.findForLogin("0901234567")).thenAnswer(invocation -> {
			assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
			credentialTransaction.set(transactions.current.get());
			return Optional.of(account);
		});
		when(accounts.findForUpdate(accountId)).thenAnswer(invocation -> {
			assertThat(transactions.current.get()).isSameAs(credentialTransaction.get());
			return Optional.of(account);
		});
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		when(passwords.matches("correct", "stored-hash")).thenReturn(true);
		when(settings.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(any()))
				.thenReturn(Optional.empty());
		session = spy(new RefreshSession());
		doReturn(sessionId).when(session).getId();
		session.setAccount(account);
		session.setExpiresAt(OffsetDateTime.now(clock).plusDays(30));
		when(sessions.save(any())).thenReturn(session);
		when(sessions.findForRotation(sessionId)).thenReturn(Optional.of(session));
		token = new RefreshToken();
		token.setSession(session);
		when(tokens.findAccountId(anyString())).thenReturn(Optional.of(accountId));
		when(tokens.findSessionId(anyString())).thenReturn(Optional.of(sessionId));
		when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));
		when(access.issue(accountId, sessionId)).thenReturn("signed-access");
		lifecycle = proxy(new TokenLifecycleService(new RefreshCredentialStore(sessions, tokens, clock), accounts,
				access, new RefreshFamilyRevocation(sessions, clock)), TokenLifecycleService.class);
		var login = proxy(
				new AccountLoginService(accounts, new LoginFailurePolicy(settings, clock), passwords, lifecycle),
				AccountLoginService.class);
		var registration = proxy(new AccountRegistrationService(accounts, customers, passwords, audit),
				AccountRegistrationService.class);
		var passwordChanges = proxy(new AccountPasswordService(accounts, passwords, lifecycle, audit),
				AccountPasswordService.class);
		operations = proxy(
				new DefaultAuthenticationOperations(login, lifecycle,
						new AccountSelfService(actor, registration, passwordChanges, login)),
				AuthenticationOperations.class);
	}


	@Test
	void automaticLockRevocationCommitsAndUnlockCannotRestoreOldCredentials() {
		account.setFailedLoginAttempts(4);
		when(sessions.findById(sessionId)).thenReturn(Optional.of(session));
		when(sessions.findAllForRevocation(accountId)).thenAnswer(invocation -> {
			assertThat(transactions.current.get()).isSameAs(credentialTransaction.get());
			return java.util.List.of(session);
		});
		assertThatThrownBy(() -> operations.signIn(new SignIn("0901234567", "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(account.getStatus()).isEqualTo(Account.LOCKED_STATUS);
		assertThat(account.getFailedLoginAttempts()).isEqualTo(5);
		assertThat(session.getRevokedAt()).isNotNull();
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isZero();
		account.setStatus(Account.ACTIVE_STATUS);
		account.setFailedLoginAttempts(0);
		doReturn(Optional.of(account)).when(accounts).findForUpdate(accountId);
		assertThatThrownBy(() -> lifecycle.authenticate(accountId, sessionId))
				.isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
		assertThatThrownBy(() -> operations.refresh(new RefreshCredentials("old-refresh")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		verify(access, never()).issue(any(), any());
	}


	@Test
	void passwordChangeAndAllFamilyRevocationJoinOneTransaction() {
		when(actor.requireAccountId()).thenReturn(accountId);
		doAnswer(invocation -> {
			assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
			credentialTransaction.set(transactions.current.get());
			return Optional.of(account);
		}).when(accounts).findForUpdate(accountId);
		when(sessions.findAllForRevocation(accountId)).thenAnswer(invocation -> {
			assertThat(transactions.current.get()).isSameAs(credentialTransaction.get());
			return java.util.List.of(session);
		});
		when(passwords.encode("new-password")).thenReturn("new-hash");
		operations.changePassword(new ChangePassword("correct", "new-password"));
		assertThat(account.getPasswordHash()).isEqualTo("new-hash");
		assertThat(account.getFailedLoginAttempts()).isZero();
		assertThat(session.getRevokedAt()).isNotNull();
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isZero();
		verify(audit).record(accountId, accountId, AccountSecurityAudit.Action.CHANGE_PASSWORD);
		verifyNoInteractions(access);
	}


	@Test
	void passwordAuditFailureRollsBackTheChangeTransaction() {
		when(actor.requireAccountId()).thenReturn(accountId);
		doReturn(Optional.of(account)).when(accounts).findForUpdate(accountId);
		when(sessions.findAllForRevocation(accountId)).thenReturn(java.util.List.of(session));
		doThrow(new IllegalStateException("audit unavailable")).when(audit).record(accountId, accountId,
				AccountSecurityAudit.Action.CHANGE_PASSWORD);
		assertThatThrownBy(() -> operations.changePassword(new ChangePassword("correct", "new-password")))
				.isInstanceOf(IllegalStateException.class);
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isZero();
		assertThat(transactions.rollbacks).isEqualTo(1);
		verifyNoInteractions(access);
	}


	@Test
	void wrongCurrentPasswordRollsBackWithoutWritingOrIncreasingLoginFailures() {
		when(actor.requireAccountId()).thenReturn(accountId);
		doReturn(Optional.of(account)).when(accounts).findForUpdate(accountId);
		account.setFailedLoginAttempts(3);
		assertThatThrownBy(() -> operations.changePassword(new ChangePassword("wrong", "new-password")))
				.isInstanceOf(CurrentPasswordMismatchException.class);
		assertThat(account.getFailedLoginAttempts()).isEqualTo(3);
		assertThat(account.getPasswordHash()).isEqualTo("stored-hash");
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isZero();
		assertThat(transactions.rollbacks).isEqualTo(1);
		verify(accounts, never()).save(any());
		verify(sessions, never()).findAllForRevocation(any());
		verifyNoInteractions(audit, access);
	}


	@Test
	void registrationAndIssuanceShareOneTransactionAndCommitTogether() {
		prepareRegistration();
		var result = operations.register(new RegisterCustomer("An", "0901234567", "password"));
		assertThat(result.accessToken()).isEqualTo("signed-access");
		assertThat(result.account().customerId()).isEqualTo(account.getCustomer().getId()).isNotNull();
		assertThat(result.account().roles()).containsExactly(mastercookvn.mastercookvn.api.ApiTypes.Role.CUSTOMER);
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isZero();
		verify(audit).record(accountId, accountId, AccountSecurityAudit.Action.REGISTER_CUSTOMER);
	}


	@Test
	void signingFailureRollsBackTheWholeRegistrationAdvice() {
		prepareRegistration();
		when(access.issue(accountId, sessionId)).thenThrow(new IllegalStateException("signing unavailable"));
		assertThatThrownBy(() -> operations.register(new RegisterCustomer("An", "0901234567", "password")))
				.isInstanceOf(IllegalStateException.class).hasMessage("signing unavailable");
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isZero();
		assertThat(transactions.rollbacks).isEqualTo(1);
	}


	private void prepareRegistration() {
		var customer = spy(new Customer());
		doReturn(UUID.randomUUID()).when(customer).getId();
		customer.setName("An");
		customer.setPhone("0901234567");
		when(customers.findForRegistration("0901234567")).thenAnswer(invocation -> {
			assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
			credentialTransaction.set(transactions.current.get());
			return Optional.of(customer);
		});
		when(accounts.saveAndFlush(any())).thenAnswer(invocation -> {
			Account created = invocation.getArgument(0);
			account.setCustomer(created.getCustomer());
			account.setDisplayName(created.getDisplayName());
			account.setPhone(created.getPhone());
			account.setPasswordHash(created.getPasswordHash());
			return account;
		});
		when(accounts.assignRole(accountId, RoleCode.CUSTOMER.name())).thenReturn(1);
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));
	}


	@Test
	void auditFailureRollsBackRegistrationAndPreventsTokenIssuance() {
		prepareRegistration();
		doThrow(new IllegalStateException("audit unavailable")).when(audit).record(accountId, accountId,
				AccountSecurityAudit.Action.REGISTER_CUSTOMER);
		assertThatThrownBy(() -> operations.register(new RegisterCustomer("An", "0901234567", "password")))
				.isInstanceOf(IllegalStateException.class).hasMessage("audit unavailable");
		assertThat(transactions.commits).isZero();
		assertThat(transactions.rollbacks).isEqualTo(1);
		verifyNoInteractions(access, sessions, tokens);
	}


	@Test
	void successfulSignInKeepsCredentialVerificationAndIssuanceInOneTransaction() {
		var result = operations.signIn(new SignIn("0901234567", "correct"));
		assertThat(result.accessToken()).isEqualTo("signed-access");
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isZero();
		assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
	}


	@Test
	void invalidCredentialsCommitTheFailedCounterThroughTheOuterFacade() {
		assertThatThrownBy(() -> operations.signIn(new SignIn("0901234567", "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(account.getFailedLoginAttempts()).isEqualTo(1);
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isZero();
		verifyNoInteractions(sessions, tokens, access);
	}


	@Test
	void unexpectedIssuanceFailureRollsBackTheWholeSignInTransaction() {
		when(access.issue(accountId, sessionId)).thenThrow(new IllegalStateException("signing unavailable"));
		assertThatThrownBy(() -> operations.signIn(new SignIn("0901234567", "correct")))
				.isInstanceOf(IllegalStateException.class);
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isZero();
		assertThat(transactions.rollbacks).isEqualTo(1);
	}


	@Test
	void replayRevocationCommitsThroughTheFacadeDespiteTheTypedFailure() {
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		token.setConsumedAt(OffsetDateTime.now(clock).minusMinutes(1));
		assertThatThrownBy(() -> operations.refresh(new RefreshCredentials("used-token")))
				.isInstanceOf(InvalidRefreshTokenException.class);
		assertThat(session.getRevokedAt()).isEqualTo(OffsetDateTime.now(clock));
		assertThat(transactions.begins).isEqualTo(1);
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isZero();
		verifyNoInteractions(access);
	}


	@Test
	void refreshInfrastructureFailuresRollBackInsteadOfBecomingInvalidCredentials() {
		when(accounts.findForUpdate(accountId)).thenThrow(new IllegalStateException("database unavailable"));
		assertThatThrownBy(() -> operations.refresh(new RefreshCredentials("token")))
				.isInstanceOf(IllegalStateException.class);
		assertThat(transactions.commits).isZero();
		assertThat(transactions.rollbacks).isEqualTo(1);
	}


	@Test
	void revokeAllRequiresAnExistingCallerTransaction() {
		assertThatThrownBy(() -> lifecycle.revokeAll(accountId)).isInstanceOf(IllegalTransactionStateException.class);
		verifyNoInteractions(sessions, tokens);
	}


	private <T> T proxy(Object target, Class<T> type) {
		var factory = new ProxyFactory(target);
		factory.setProxyTargetClass(true);
		factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
		return type.cast(factory.getProxy());
	}


	private static final class RecordingTransactions extends AbstractPlatformTransactionManager {
		private final ThreadLocal<State> current = new ThreadLocal<>();

		private int begins;

		private int commits;

		private int rollbacks;

		@Override
		protected Object doGetTransaction() {
			return current.get() == null ? new State() : current.get();
		}


		@Override
		protected boolean isExistingTransaction(Object transaction) {
			return ((State) transaction).active;
		}


		@Override
		protected void doBegin(Object transaction, TransactionDefinition definition) {
			var state = (State) transaction;
			state.active = true;
			current.set(state);
			begins++;
		}


		@Override
		protected void doCommit(DefaultTransactionStatus status) {
			commits++;
		}


		@Override
		protected void doRollback(DefaultTransactionStatus status) {
			rollbacks++;
		}


		@Override
		protected void doSetRollbackOnly(DefaultTransactionStatus status) {
			((State) status.getTransaction()).rollbackOnly = true;
		}


		@Override
		protected void doCleanupAfterCompletion(Object transaction) {
			current.remove();
		}
	}

	private static final class State implements SmartTransactionObject {
		private boolean active;

		private boolean rollbackOnly;

		@Override
		public boolean isRollbackOnly() {
			return rollbackOnly;
		}
	}
}
