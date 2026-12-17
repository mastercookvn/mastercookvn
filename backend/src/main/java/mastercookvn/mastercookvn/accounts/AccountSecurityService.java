package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class AccountSecurityService {
	private final AccountRepository accounts;

	private final PasswordEncoder passwords;

	private final TokenLifecycleService tokens;

	private final AccountSecurityAudit audit;

	public AccountSecurityService(AccountRepository accounts, PasswordEncoder passwords, TokenLifecycleService tokens,
			AccountSecurityAudit audit) {
		this.accounts = accounts;
		this.passwords = passwords;
		this.tokens = tokens;
		this.audit = audit;
	}


	public AccountView lock(UUID actorId, UUID accountId, AccountLock request) {
		Account account = accounts.findForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
		Set<RoleCode> currentRoles = accounts.findRoleCodes(accountId);
		AccountSecurityAudit.Action action;
		if (request.locked()) {
			if (Account.ACTIVE_STATUS.equals(account.getStatus()) && currentRoles.contains(RoleCode.BRANCH_MANAGER)
					&& accounts.countActiveWithRoleExcept(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS,
							accountId) < 1) {
				throw new LastBranchManagerException();
			}
			account.setStatus(Account.LOCKED_STATUS);
			tokens.revokeAll(accountId);
			action = AccountSecurityAudit.Action.LOCK_ACCOUNT;
		} else {
			account.setStatus(Account.ACTIVE_STATUS);
			account.setFailedLoginAttempts(0);
			action = AccountSecurityAudit.Action.UNLOCK_ACCOUNT;
		}
		accounts.save(account);
		audit.record(actorId, accountId, action);
		return AccountViews.from(account, currentRoles);
	}


	public void reset(UUID actorId, UUID accountId, ResetPassword request) {
		AccountIdentityPolicy.validateNewPassword(request.temporaryPassword());
		Account account = accounts.findForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
		account.setPasswordHash(passwords.encode(request.temporaryPassword()));
		account.setFailedLoginAttempts(0);
		accounts.save(account);
		tokens.revokeAll(accountId);
		audit.record(actorId, accountId, AccountSecurityAudit.Action.RESET_PASSWORD);
	}
}
