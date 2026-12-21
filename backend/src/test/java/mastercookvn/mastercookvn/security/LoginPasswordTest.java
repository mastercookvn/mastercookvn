package mastercookvn.mastercookvn.security;

import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.AccountDtos.SignIn;
import mastercookvn.mastercookvn.accounts.AccountLoginService;
import mastercookvn.mastercookvn.accounts.AccountRepository;
import mastercookvn.mastercookvn.accounts.InvalidCredentialsException;
import mastercookvn.mastercookvn.accounts.LoginFailurePolicy;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.settings.BusinessSettingsRepository;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LoginPasswordTest {
	@Test
	void encoderVerifiesHashesAndRejectsPlaintextStorage() {
		var passwords = new LoginConfiguration().passwordEncoder();
		String encoded = passwords.encode("a private password");
		assertThat(encoded).startsWith("{bcrypt}").doesNotContain("a private password");
		assertThat(passwords.matches("a private password", encoded)).isTrue();
		assertThat(passwords.matches("wrong", encoded)).isFalse();
		assertThatThrownBy(() -> passwords.matches("plaintext", "{noop}plaintext"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> passwords.matches("plaintext", "plaintext"))
				.isInstanceOf(IllegalArgumentException.class);
	}


	@Test
	void realHashesAcceptLegacyAndBoundaryPasswordsWithoutTransformingInput() {
		var passwords = new LoginConfiguration().passwordEncoder();
		var accounts = mock(AccountRepository.class);
		var settings = mock(BusinessSettingsRepository.class);
		var service = new AccountLoginService(accounts, new LoginFailurePolicy(settings, Clock.systemUTC()), passwords,
				mock(mastercookvn.mastercookvn.accounts.TokenLifecycleService.class));
		var account = new Account();
		account.setPhone("0901234567");
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findForLogin("0901234567")).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(null)).thenReturn(Set.of(RoleCode.CONSULTANT));
		for (String password : new String[]{"1234", "  mật khẩu riêng  ", "a".repeat(72), "ế".repeat(24)}) {
			account.setPasswordHash(passwords.encode(password));
			assertThat(service.authenticate(new SignIn("0084 (901) 234-567", password)).phone())
					.isEqualTo("0901234567");
		}
	}


	@Test
	void passwordsAreNeitherTrimmedNorUnicodeNormalizedBeforeMatching() {
		var passwords = new LoginConfiguration().passwordEncoder();
		var accounts = mock(AccountRepository.class);
		var settings = mock(BusinessSettingsRepository.class);
		var service = new AccountLoginService(accounts, new LoginFailurePolicy(settings, Clock.systemUTC()), passwords,
				mock(mastercookvn.mastercookvn.accounts.TokenLifecycleService.class));
		var account = new Account();
		account.setPhone("0901234567");
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash(passwords.encode(" éabcdefg "));
		when(accounts.findForLogin("0901234567")).thenReturn(Optional.of(account));
		when(accounts.findRoleCodes(null)).thenReturn(Set.of(RoleCode.CONSULTANT));
		when(settings.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(any()))
				.thenReturn(Optional.empty());
		for (String different : new String[]{"éabcdefg", " e\u0301abcdefg "}) {
			assertThatThrownBy(() -> service.authenticate(new SignIn(account.getPhone(), different)))
					.isInstanceOf(InvalidCredentialsException.class);
		}
		assertThat(service.authenticate(new SignIn(account.getPhone(), " éabcdefg ")).phone()).isEqualTo("0901234567");
	}
}
