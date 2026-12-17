package mastercookvn.mastercookvn.accounts;

import java.util.EnumSet;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.BootstrapAdminService.ProvisionManager;
import mastercookvn.mastercookvn.accounts.BootstrapAdminService.RecoverManager;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("bootstrap-admin")
public class BootstrapAccountWriter {
	private final AccountRepository accounts;

	private final PasswordEncoder passwords;

	private final AccountSecurityAudit audit;

	private final RefreshFamilyRevocation revocation;

	public BootstrapAccountWriter(AccountRepository accounts, PasswordEncoder passwords, AccountSecurityAudit audit,
			RefreshFamilyRevocation revocation) {
		this.accounts = accounts;
		this.passwords = passwords;
		this.audit = audit;
		this.revocation = revocation;
	}


	public UUID create(String phone, ProvisionManager input) {
		Account account = new Account();
		account.setPhone(phone);
		account.setDisplayName(AccountIdentityPolicy.normalizeName(input.displayName()));
		account.setPasswordHash(passwords.encode(input.password()));
		account.setStatus(Account.ACTIVE_STATUS);
		try {
			account = accounts.saveAndFlush(account);
		} catch (DataIntegrityViolationException failure) {
			throw AccountConstraintViolations.translate(failure);
		}
		AccountRoleAssignments.assignInternal(account, EnumSet.of(RoleCode.BRANCH_MANAGER), accounts);
		audit.record(null, account.getId(), AccountSecurityAudit.Action.BOOTSTRAP_BRANCH_MANAGER);
		return account.getId();
	}


	public void recover(Account account, RecoverManager input) {
		account.setPasswordHash(passwords.encode(input.password()));
		account.setFailedLoginAttempts(0);
		account.setStatus(Account.ACTIVE_STATUS);
		accounts.save(account);
		revocation.revokeAll(input.accountId());
		audit.record(null, input.accountId(), AccountSecurityAudit.Action.RECOVER_BRANCH_MANAGER);
	}
}
