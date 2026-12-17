package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.AccountView;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class AccountRoleChanges {
	private final AccountRepository accounts;

	private final TokenLifecycleService tokens;

	private final AccountSecurityAudit audit;

	public AccountRoleChanges(AccountRepository accounts, TokenLifecycleService tokens, AccountSecurityAudit audit) {
		this.accounts = accounts;
		this.tokens = tokens;
		this.audit = audit;
	}


	public AccountView created(UUID actorId, Account account, Set<RoleCode> internalRoles) {
		AccountRoleAssignments.assignInternal(account, internalRoles, accounts);
		audit.record(actorId, account.getId(), AccountSecurityAudit.Action.CREATE_INTERNAL_ACCOUNT);
		return AccountViews.from(account, internalRoles);
	}


	public AccountView updated(UUID actorId, Account account, Set<RoleCode> currentRoles, Set<RoleCode> internalRoles) {
		Set<RoleCode> resultingRoles = EnumSet.copyOf(internalRoles);
		if (currentRoles.contains(RoleCode.CUSTOMER)) {
			resultingRoles.add(RoleCode.CUSTOMER);
		}
		if (!resultingRoles.equals(currentRoles)) {
			accounts.deleteInternalRoles(account.getId(), RoleCode.CUSTOMER.name());
			AccountRoleAssignments.assignInternal(account, internalRoles, accounts);
			tokens.revokeAll(account.getId());
		}
		audit.record(actorId, account.getId(), AccountSecurityAudit.Action.UPDATE_ACCOUNT);
		return AccountViews.from(account, resultingRoles);
	}
}
