package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class AccountPasswordService {
	private final AccountRepository accounts;

	private final PasswordEncoder passwords;

	private final TokenLifecycleService tokens;

	private final AccountSecurityAudit audit;

	public AccountPasswordService(AccountRepository accounts, PasswordEncoder passwords, TokenLifecycleService tokens,
			AccountSecurityAudit audit) {
		this.accounts = accounts;
		this.passwords = passwords;
		this.tokens = tokens;
		this.audit = audit;
	}


	@Transactional
	public void change(UUID actorId, ChangePassword input) {
		Account account = accounts.findForUpdate(actorId).orElseThrow(InvalidCredentialsException::new);
		if (!Account.ACTIVE_STATUS.equals(account.getStatus()) || accounts.findRoleCodes(actorId).isEmpty()) {
			throw new InvalidCredentialsException();
		}
		String currentPassword = input.currentPassword();
		if (currentPassword == null
				|| currentPassword
						.getBytes(StandardCharsets.UTF_8).length > AccountIdentityPolicy.MAXIMUM_PASSWORD_BYTES
				|| !passwords.matches(currentPassword, account.getPasswordHash())) {
			throw new CurrentPasswordMismatchException();
		}
		AccountIdentityPolicy.validateNewPassword(input.newPassword());
		account.setPasswordHash(passwords.encode(input.newPassword()));
		account.setFailedLoginAttempts(0);
		accounts.save(account);
		tokens.revokeAll(actorId);
		audit.record(actorId, actorId, AccountSecurityAudit.Action.CHANGE_PASSWORD);
	}
}
