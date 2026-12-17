package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class AccountLoginService {
	private final AccountRepository accounts;

	private final LoginFailurePolicy failures;

	private final PasswordEncoder passwords;

	private final TokenLifecycleService tokens;

	private final String dummyHash;

	public AccountLoginService(AccountRepository accounts, LoginFailurePolicy failures, PasswordEncoder passwords,
			TokenLifecycleService tokens) {
		this.accounts = accounts;
		this.failures = failures;
		this.passwords = passwords;
		this.tokens = tokens;
		this.dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
	}


	@Transactional(readOnly = true)
	public AccountView current(java.util.UUID accountId) {
		Account account = accounts.findById(accountId).orElseThrow(InvalidCredentialsException::new);
		if (!Account.ACTIVE_STATUS.equals(account.getStatus())) {
			throw new InvalidCredentialsException();
		}
		AccountView view = AccountViews.from(account, accounts.findRoleCodes(accountId));
		if (view.roles().isEmpty()) {
			throw new InvalidCredentialsException();
		}
		return view;
	}


	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public AccountView authenticate(SignIn request) {
		String phone = loginPhone(request);
		Account account = accounts.findForLogin(phone).orElse(null);
		if (account == null || !Account.ACTIVE_STATUS.equals(account.getStatus())) {
			passwords.matches(request.password(), dummyHash);
			throw new InvalidCredentialsException();
		}
		if (!passwords.matches(request.password(), account.getPasswordHash())) {
			recordFailure(account);
			throw new InvalidCredentialsException();
		}
		AccountView view = AccountViews.from(account, accounts.findRoleCodes(account.getId()));
		if (view.roles().isEmpty()) {
			throw new InvalidCredentialsException();
		}
		account.setFailedLoginAttempts(0);
		accounts.save(account);
		return view;
	}


	private static String loginPhone(SignIn request) {
		String phone;
		try {
			phone = AccountIdentityPolicy.normalizePhone(request.phone());
		} catch (InvalidPhoneException exception) {
			throw new InvalidCredentialsException();
		}
		if (request.password().getBytes(StandardCharsets.UTF_8).length > AccountIdentityPolicy.MAXIMUM_PASSWORD_BYTES) {
			throw new InvalidCredentialsException();
		}
		return phone;
	}


	private void recordFailure(Account account) {
		int maximumFailures = failures.maximumFailures();
		account.setFailedLoginAttempts(Math.min(account.getFailedLoginAttempts(), maximumFailures - 1) + 1);
		if (account.getFailedLoginAttempts() >= maximumFailures) {
			account.setStatus(Account.LOCKED_STATUS);
			tokens.revokeAll(account.getId());
		}
		accounts.save(account);
	}
}
