package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("bootstrap-admin")
public class BootstrapAdminService {
	private final AccountRepository accounts;

	private final AccountAdministrationGuard guard;

	private final PasswordEncoder passwords;

	private final AccountSecurityAudit audit;

	private final RefreshSessionRepository families;

	private final Clock clock;

	public BootstrapAdminService(AccountRepository accounts, AccountAdministrationGuard guard,
			PasswordEncoder passwords, AccountSecurityAudit audit, RefreshSessionRepository families, Clock clock) {
		this.accounts = accounts;
		this.guard = guard;
		this.passwords = passwords;
		this.audit = audit;
		this.families = families;
		this.clock = clock;
	}


	@Transactional
	public UUID provision(ProvisionManager input) {
		String phone = AccountIdentityPolicy.normalizePhone(input.phone());
		AccountIdentityPolicy.validateNewPassword(input.password());
		if (input.displayName() == null || AccountIdentityPolicy.normalizeName(input.displayName()).isBlank()) {
			throw new BootstrapAdminDeniedException();
		}
		guard.lock();
		guard.lockManagerAccountsAndTargets(Set.of());
		if (guard.managerWasAssigned() || !accounts.findAccountIdsWithRole(RoleCode.BRANCH_MANAGER).isEmpty()) {
			throw new BootstrapAdminDeniedException();
		}
		if (accounts.existsByPhone(phone)) {
			throw new AccountPhoneConflictException();
		}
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


	@Transactional
	public void recover(RecoverManager input) {
		AccountIdentityPolicy.validateNewPassword(input.password());
		if (input.accountId() == null) {
			throw new BootstrapAdminDeniedException();
		}
		guard.lock();
		guard.lockManagerAccountsAndTargets(Set.of(input.accountId()));
		if (accounts.countActiveWithRole(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS) != 0) {
			throw new BootstrapAdminDeniedException();
		}
		Account account = accounts.findById(input.accountId()).orElseThrow(BootstrapAdminDeniedException::new);
		if (!accounts.findRoleCodes(input.accountId()).contains(RoleCode.BRANCH_MANAGER)) {
			throw new BootstrapAdminDeniedException();
		}
		account.setPasswordHash(passwords.encode(input.password()));
		account.setFailedLoginAttempts(0);
		account.setStatus(Account.ACTIVE_STATUS);
		accounts.save(account);
		OffsetDateTime now = OffsetDateTime.now(clock);
		for (RefreshSession family : families.findAllForRevocation(input.accountId())) {
			family.setRevokedAt(now);
			families.save(family);
		}
		audit.record(null, input.accountId(), AccountSecurityAudit.Action.RECOVER_BRANCH_MANAGER);
	}

	public record ProvisionManager(String displayName, String phone, String password) {
		@Override
		public String toString() {
			return "ProvisionManager[redacted]";
		}
	}

	public record RecoverManager(UUID accountId, String password) {
		@Override
		public String toString() {
			return "RecoverManager[redacted]";
		}
	}
}
