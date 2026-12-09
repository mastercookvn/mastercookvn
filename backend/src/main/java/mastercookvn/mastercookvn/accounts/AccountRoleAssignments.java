package mastercookvn.mastercookvn.accounts;

import java.util.Set;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;

public final class AccountRoleAssignments {
	private AccountRoleAssignments() {
	}


	public static void assignInternal(Account account, Set<RoleCode> roles, AccountRepository accounts) {
		for (RoleCode role : roles) {
			if (role == RoleCode.CUSTOMER) {
				throw new IllegalArgumentException("CUSTOMER is not an internal role");
			}
			if (accounts.assignRole(account.getId(), role.name()) != 1) {
				throw new IllegalStateException("The fixed role is missing: " + role);
			}
		}
	}


	public static void assignCustomer(Account account, AccountRepository accounts) {
		if (account.getCustomer() == null) {
			throw new IllegalStateException("CUSTOMER requires a linked customer");
		}
		if (accounts.assignRole(account.getId(), RoleCode.CUSTOMER.name()) != 1) {
			throw new IllegalStateException("The fixed CUSTOMER role is missing");
		}
	}
}
