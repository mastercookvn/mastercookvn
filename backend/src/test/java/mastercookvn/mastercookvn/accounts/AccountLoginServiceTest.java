package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.settings.BusinessSettings;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountLoginServiceTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final BusinessSettingsRepository settings = mock(BusinessSettingsRepository.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final TokenLifecycleService tokens = mock(TokenLifecycleService.class);

	private AccountLoginService service;

	private Account account;

	@BeforeEach
	void setUp() {
		when(passwords.encode(any())).thenReturn("dummy-hash");
		service = new AccountLoginService(accounts,
				new LoginFailurePolicy(settings, Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), ZoneOffset.UTC)),
				passwords, tokens);
		account = new Account();
		account.setPhone("0901234567");
		account.setDisplayName("Quản lý");
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash("stored-hash");
		when(accounts.findForLogin("0901234567")).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(null)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER, RoleCode.CONSULTANT));
		when(settings.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(any()))
				.thenReturn(Optional.empty());
	}


	@Test
	void normalizesPhoneLoadsAllRolesAndResetsFailures() {
		account.setFailedLoginAttempts(3);
		when(passwords.matches("correct", "stored-hash")).thenReturn(true);
		var result = service.authenticate(new AccountDtos.SignIn(" +84 (90) 123-4567 ", "correct"));
		assertThat(result.phone()).isEqualTo("0901234567");
		assertThat(result.roles()).containsExactlyInAnyOrder(ApiTypes.Role.BRANCH_MANAGER, ApiTypes.Role.CONSULTANT);
		assertThat(account.getFailedLoginAttempts()).isZero();
		verify(accounts).save(account);
	}


	@Test
	void fifthFailureLocksUntilManagerUnlocks() {
		account.setFailedLoginAttempts(4);
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(account.getPhone(), "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(account.getFailedLoginAttempts()).isEqualTo(5);
		assertThat(account.getStatus()).isEqualTo(Account.LOCKED_STATUS);
		verify(tokens).revokeAll(account.getId());
		verify(accounts).save(account);
	}


	@Test
	void usesCurrentConfiguredThresholdNotFutureSettings() {
		BusinessSettings policy = new BusinessSettings();
		policy.setMaximumFailedLoginAttempts(2);
		when(settings.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(any()))
				.thenReturn(Optional.of(policy));
		account.setFailedLoginAttempts(1);
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(account.getPhone(), "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(account.getStatus()).isEqualTo(Account.LOCKED_STATUS);
		verify(settings).findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(
				java.time.OffsetDateTime.parse("2026-12-04T00:00:00Z"));
	}


	@Test
	void unknownLockedAndWrongPasswordHaveSamePublicFailure() {
		when(accounts.findForLogin("0900000000")).thenReturn(Optional.empty());
		for (String phone : new String[]{"0900000000", account.getPhone()}) {
			assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(phone, "wrong")))
					.isInstanceOf(InvalidCredentialsException.class)
					.hasMessage("Số điện thoại hoặc mật khẩu không đúng, hoặc tài khoản đã bị khóa.");
		}
		account.setStatus(Account.LOCKED_STATUS);
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(account.getPhone(), "correct")))
				.isInstanceOf(InvalidCredentialsException.class)
				.hasMessage("Số điện thoại hoặc mật khẩu không đúng, hoặc tài khoản đã bị khóa.");
		verify(passwords).matches("wrong", "dummy-hash");
		verify(passwords).matches("correct", "dummy-hash");
	}


	@Test
	void unknownPhoneDoesNotChangeAnyAccount() {
		when(accounts.findForLogin("0900000000")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn("0900000000", "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		verify(accounts, never()).save(any());
	}


	@Test
	void invalidPhoneAndOversizedPasswordFailSafely() {
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn("not a phone", "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(account.getPhone(), "a".repeat(73))))
				.isInstanceOf(InvalidCredentialsException.class);
		verify(accounts, never()).findForLogin(any());
	}


	@Test
	void malformedPhonesKeepTheGenericCredentialFailureWithoutAccountLookup() {
		for (String phone : new String[]{null, "", " ", "not a phone", "901234567"}) {
			assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(phone, "wrong")))
					.isInstanceOfSatisfying(InvalidCredentialsException.class, error -> {
						assertThat(error.code()).isEqualTo("INVALID_CREDENTIALS");
						assertThat(error.getMessage())
								.isEqualTo("Số điện thoại hoặc mật khẩu không đúng, hoặc tài khoản đã bị khóa.");
					});
		}
		verify(accounts, never()).findForLogin(any());
	}


	@Test
	void oversizedMultibytePasswordsDoNotReachCredentialVerification() {
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(account.getPhone(), "ế".repeat(25))))
				.isInstanceOf(InvalidCredentialsException.class);
		verify(accounts, never()).findForLogin(any());
		verify(passwords, never()).matches(any(), any());
	}


	@Test
	void accountWithoutAssignedRolesCannotEstablishSession() {
		when(passwords.matches("correct", "stored-hash")).thenReturn(true);
		when(accounts.findRoleCodes(null)).thenReturn(Set.of());
		assertThatThrownBy(() -> service.authenticate(new AccountDtos.SignIn(account.getPhone(), "correct")))
				.isInstanceOf(InvalidCredentialsException.class);
	}
}
