package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;

public final class AccountRoleAssignments {
	private AccountRoleAssignments() {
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
