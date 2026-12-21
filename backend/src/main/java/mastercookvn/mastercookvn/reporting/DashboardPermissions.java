package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.util.EnumSet;
import java.util.Set;
import mastercookvn.mastercookvn.reporting.ReportingDtos.DashboardBlock;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

final class DashboardPermissions {
	private DashboardPermissions() {
	}


	static Set<DashboardBlock> allowed() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (ApiRoles.allows(authentication, new Role[]{Role.BRANCH_MANAGER})) {
			return EnumSet.allOf(DashboardBlock.class);
		}
		var result = EnumSet.noneOf(DashboardBlock.class);
		if (ApiRoles.allows(authentication, new Role[]{Role.CONSULTANT})) {
			result.addAll(EnumSet.of(DashboardBlock.ORDERS_AWAITING_SURVEY, DashboardBlock.ORDERS_AWAITING_ACCEPTANCE,
					DashboardBlock.CONTRACTS_EXPIRING, DashboardBlock.CONTRACTS_AWAITING_CONFIRMATION,
					DashboardBlock.CONTRACTS_AWAITING_DEPOSIT, DashboardBlock.PENDING_ADDENDA));
		}
		if (ApiRoles.allows(authentication, new Role[]{Role.ACCOUNTANT})) {
			result.addAll(
					EnumSet.of(DashboardBlock.CONTRACTS_AWAITING_DEPOSIT, DashboardBlock.MEALS_AWAITING_SETTLEMENT,
							DashboardBlock.REFUNDS_DUE, DashboardBlock.INVENTORY_AWAITING_CLOSE));
		}
		if (ApiRoles.allows(authentication, new Role[]{Role.STOREKEEPER})) {
			result.addAll(EnumSet.of(DashboardBlock.MEALS_AWAITING_ISSUE, DashboardBlock.MEALS_AWAITING_COUNT,
					DashboardBlock.EQUIPMENT_BELOW_MINIMUM));
		}
		if (ApiRoles.allows(authentication, new Role[]{Role.HR_MANAGER})) {
			result.add(DashboardBlock.MEALS_BELOW_SUGGESTED_STAFFING);
		}
		if (result.isEmpty()) {
			throw new AccessDeniedException("Bạn không có quyền xem bảng điều hành.");
		}
		return result;
	}
}
