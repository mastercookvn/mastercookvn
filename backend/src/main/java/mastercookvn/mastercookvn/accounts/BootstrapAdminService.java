package mastercookvn.mastercookvn.accounts;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("bootstrap-admin")
public class BootstrapAdminService {
	private final AccountRepository accounts;

	private final AccountAdministrationGuard guard;

	private final BootstrapAccountWriter writer;

	public BootstrapAdminService(AccountRepository accounts, AccountAdministrationGuard guard,
			BootstrapAccountWriter writer) {
		this.accounts = accounts;
		this.guard = guard;
		this.writer = writer;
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
		return writer.create(phone, input);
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
		writer.recover(account, input);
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
