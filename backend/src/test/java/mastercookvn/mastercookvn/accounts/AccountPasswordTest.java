package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos.ChangePassword;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountPasswordTest {
	private final UUID accountId = UUID.randomUUID();

	private final AccountRepository accounts = mock(AccountRepository.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final TokenLifecycleService tokens = mock(TokenLifecycleService.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private Account account;

	private AccountPasswordService service;

	@BeforeEach
	void setUp() {
		account = new Account();
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash("old-hash");
		account.setFailedLoginAttempts(3);
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));
		when(passwords.matches("old", "old-hash")).thenReturn(true);
		when(passwords.encode(anyString())).thenReturn("new-hash");
		service = new AccountPasswordService(accounts, passwords, tokens, audit);
	}


	@Test
	void changesTheHashAndRevokesAllFamiliesAfterLockingTheAccount() {
		String newPassword = "  mật khẩu mới  ";
		service.change(accountId, new ChangePassword("old", newPassword));
		assertThat(account.getPasswordHash()).isEqualTo("new-hash");
		assertThat(account.getFailedLoginAttempts()).isZero();
		assertThat(account.getStatus()).isEqualTo(Account.ACTIVE_STATUS);
		var order = inOrder(accounts, passwords, tokens, audit);
		order.verify(accounts).findForUpdate(accountId);
		order.verify(accounts).findRoleCodes(accountId);
		order.verify(passwords).matches("old", "old-hash");
		order.verify(passwords).encode(newPassword);
		order.verify(accounts).save(account);
		order.verify(tokens).revokeAll(accountId);
		order.verify(audit).record(accountId, accountId, AccountSecurityAudit.Action.CHANGE_PASSWORD);
		verify(tokens, never()).issue(any());
	}


	@Test
	void wrongCurrentPasswordDoesNotWriteOrIncreaseTheLoginCounter() {
		assertThatThrownBy(() -> service.change(accountId, new ChangePassword("wrong", "new-password")))
				.isInstanceOf(CurrentPasswordMismatchException.class).hasMessageNotContaining("wrong");
		assertUnchanged();
		verify(passwords, never()).encode(anyString());
	}


	@Test
	void invalidNewPasswordsLeaveAllAuthenticationStateUnchanged() {
		for (String input : new String[]{null, "", "1234567", "a".repeat(73), "ế".repeat(25), "😀".repeat(4)}) {
			assertThatThrownBy(() -> service.change(accountId, new ChangePassword("old", input)))
					.isInstanceOf(PasswordPolicyViolationException.class);
			assertUnchanged();
		}
		verify(passwords, never()).encode(anyString());
	}


	@Test
	void acceptsExactUnicodeBoundariesWithoutNormalizingOrTrimming() {
		for (String input : new String[]{"a".repeat(72), "ế".repeat(24), "😀".repeat(8), " e\u0301abcdefg "}) {
			account.setPasswordHash("old-hash");
			service.change(accountId, new ChangePassword("old", input));
			verify(passwords).encode(input);
		}
	}


	@Test
	void currentPasswordsOverTheByteLimitAreNotTruncatedOrSentToTheEncoder() {
		for (String input : new String[]{null, "a".repeat(73), "ế".repeat(25)}) {
			assertThatThrownBy(() -> service.change(accountId, new ChangePassword(input, "new-password")))
					.isInstanceOf(CurrentPasswordMismatchException.class);
			assertUnchanged();
		}
		verifyNoInteractions(passwords);
	}


	@Test
	void missingInactiveAndRolelessAccountsFailClosedBeforePasswordVerification() {
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.change(accountId, new ChangePassword("old", "new-password")))
				.isInstanceOf(InvalidCredentialsException.class);
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		for (String status : new String[]{Account.LOCKED_STATUS, "UNKNOWN"}) {
			account.setStatus(status);
			assertThatThrownBy(() -> service.change(accountId, new ChangePassword("old", "new-password")))
					.isInstanceOf(InvalidCredentialsException.class);
		}
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of());
		assertThatThrownBy(() -> service.change(accountId, new ChangePassword("old", "new-password")))
				.isInstanceOf(InvalidCredentialsException.class);
		verifyNoInteractions(passwords, tokens, audit);
		verify(accounts, never()).save(any());
	}


	private void assertUnchanged() {
		assertThat(account.getPasswordHash()).isEqualTo("old-hash");
		assertThat(account.getFailedLoginAttempts()).isEqualTo(3);
		verify(accounts, never()).save(any());
		verifyNoInteractions(tokens, audit);
	}
}
