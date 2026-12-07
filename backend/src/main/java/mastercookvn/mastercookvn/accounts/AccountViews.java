package mastercookvn.mastercookvn.accounts;

import java.util.Set;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;

final class AccountViews {
	private AccountViews() {
	}


	static AccountDtos.AccountView from(Account account, Set<RoleCode> codes) {
		Set<Role> roles = codes.stream().map(code -> switch (code) {
			case CUSTOMER -> Role.CUSTOMER;
			case BRANCH_MANAGER -> Role.BRANCH_MANAGER;
			case CONSULTANT -> Role.CONSULTANT;
			case ACCOUNTANT -> Role.ACCOUNTANT;
			case STOREKEEPER -> Role.STOREKEEPER;
			case HR_MANAGER -> Role.HR_MANAGER;
		}).collect(Collectors.toUnmodifiableSet());
		return new AccountDtos.AccountView(account.getId(), account.getDisplayName(), account.getPhone(), roles,
				!Account.ACTIVE_STATUS.equals(account.getStatus()),
				account.getCustomer() == null ? null : account.getCustomer().getId(),
				account.getStaff() == null ? null : account.getStaff().getId());
	}
}
