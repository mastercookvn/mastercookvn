package mastercookvn.mastercookvn.accounts;

import java.util.EnumSet;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Lazy: the DB-free api test contexts start without repository beans.
@Lazy
@Service
@Profile("api")
public class BranchManagerBootstrap {
	private final AccountRepository accounts;

	private final AccountAdministrationGuard guard;

	private final PasswordEncoder passwords;

	private final AccountSecurityAudit audit;

	public BranchManagerBootstrap(AccountRepository accounts, AccountAdministrationGuard guard,
			PasswordEncoder passwords, AccountSecurityAudit audit) {
		this.accounts = accounts;
		this.guard = guard;
		this.passwords = passwords;
		this.audit = audit;
	}


	@Transactional
	public boolean createIfAbsent(String rawPhone, String rawPassword, String rawDisplayName) {
		String phone = AccountIdentityPolicy.normalizePhone(rawPhone);
		AccountIdentityPolicy.validateNewPassword(rawPassword);
		guard.lock();
		guard.lockManagerAccountsAndTargets(java.util.Set.of());
		if (accounts.countActiveWithRole(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS) > 0) {
			return false;
		}
		if (accounts.existsByPhone(phone)) {
			throw new AccountPhoneConflictException();
		}

		Account account = new Account();
		account.setPhone(phone);
		account.setDisplayName(AccountIdentityPolicy.normalizeName(rawDisplayName));
		account.setPasswordHash(passwords.encode(rawPassword));
		account.setStatus(Account.ACTIVE_STATUS);
		try {
			account = accounts.saveAndFlush(account);
		} catch (DataIntegrityViolationException failure) {
			throw AccountConstraintViolations.translate(failure);
		}
		AccountRoleAssignments.assignInternal(account, EnumSet.of(RoleCode.BRANCH_MANAGER), accounts);
		audit.record(account.getId(), account.getId(), AccountSecurityAudit.Action.BOOTSTRAP_BRANCH_MANAGER);
		return true;
	}
}
