package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class AccountLoginService {
	private static final int DEFAULT_MAXIMUM_FAILURES = 5;

	private final AccountRepository accounts;

	private final mastercookvn.mastercookvn.settings.BusinessSettingsRepository settings;

	private final PasswordEncoder passwords;

	private final Clock clock;

	private final TokenLifecycleService tokens;

	private final String dummyHash;

	public AccountLoginService(AccountRepository accounts,
			mastercookvn.mastercookvn.settings.BusinessSettingsRepository settings, PasswordEncoder passwords,
			Clock clock, TokenLifecycleService tokens) {
		this.accounts = accounts;
		this.settings = settings;
		this.passwords = passwords;
		this.clock = clock;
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
		String phone;
		try {
			phone = AccountIdentityPolicy.normalizePhone(request.phone());
		} catch (InvalidPhoneException exception) {
			throw new InvalidCredentialsException();
		}
		if (request.password().getBytes(StandardCharsets.UTF_8).length > AccountIdentityPolicy.MAXIMUM_PASSWORD_BYTES) {
			throw new InvalidCredentialsException();
		}
		Account account = accounts.findForLogin(phone).orElse(null);
		if (account == null || !Account.ACTIVE_STATUS.equals(account.getStatus())) {
			passwords.matches(request.password(), dummyHash);
			throw new InvalidCredentialsException();
		}
		if (!passwords.matches(request.password(), account.getPasswordHash())) {
			int maximumFailures = settings
					.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(OffsetDateTime.now(clock))
					.map(policy -> policy.getMaximumFailedLoginAttempts()).orElse(DEFAULT_MAXIMUM_FAILURES);
			if (maximumFailures < 1) {
				throw new IllegalStateException("Invalid failed-login policy");
			}
			account.setFailedLoginAttempts(Math.min(account.getFailedLoginAttempts(), maximumFailures - 1) + 1);
			if (account.getFailedLoginAttempts() >= maximumFailures) {
				account.setStatus(Account.LOCKED_STATUS);
				tokens.revokeAll(account.getId());
			}
			accounts.save(account);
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
}
