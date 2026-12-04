package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class AccountLoginService {
	private static final int DEFAULT_MAXIMUM_FAILURES = 5;

	private static final int MAXIMUM_PASSWORD_BYTES = 72;

	private final AccountRepository accounts;

	private final mastercookvn.mastercookvn.settings.BusinessSettingsRepository settings;

	private final PasswordEncoder passwords;

	private final Clock clock;

	private final String dummyHash;

	public AccountLoginService(AccountRepository accounts,
			mastercookvn.mastercookvn.settings.BusinessSettingsRepository settings, PasswordEncoder passwords,
			Clock clock) {
		this.accounts = accounts;
		this.settings = settings;
		this.passwords = passwords;
		this.clock = clock;
		this.dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
	}


	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public AccountView authenticate(SignIn request) {
		String phone = request.phone().strip().replaceAll("[\\s()\\-]", "");
		if (phone.startsWith("+84")) {
			phone = "0" + phone.substring(3);
		} else if (phone.startsWith("0084")) {
			phone = "0" + phone.substring(4);
		}
		if (!phone.matches("0[0-9]{9,10}")
				|| request.password().getBytes(StandardCharsets.UTF_8).length > MAXIMUM_PASSWORD_BYTES) {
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
			}
			accounts.save(account);
			throw new InvalidCredentialsException();
		}
		Set<Role> roles = accounts.findRoleCodes(account.getId()).stream().map(code -> switch (code) {
			case CUSTOMER -> Role.CUSTOMER;
			case BRANCH_MANAGER -> Role.BRANCH_MANAGER;
			case CONSULTANT -> Role.CONSULTANT;
			case ACCOUNTANT -> Role.ACCOUNTANT;
			case STOREKEEPER -> Role.STOREKEEPER;
			case HR_MANAGER -> Role.HR_MANAGER;
		}).collect(Collectors.toUnmodifiableSet());
		if (roles.isEmpty()) {
			throw new InvalidCredentialsException();
		}
		account.setFailedLoginAttempts(0);
		accounts.save(account);
		return new AccountView(account.getId(), account.getDisplayName(), account.getPhone(), roles, false,
				account.getCustomer() == null ? null : account.getCustomer().getId(),
				account.getStaff() == null ? null : account.getStaff().getId());
	}
}
