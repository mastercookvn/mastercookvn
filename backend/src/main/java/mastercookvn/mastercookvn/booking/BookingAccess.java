package mastercookvn.mastercookvn.booking;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class BookingAccess {
	private final CurrentAccount currentAccount;

	private final AccountRepository accounts;

	public BookingAccess(CurrentAccount currentAccount, AccountRepository accounts) {
		this.currentAccount = currentAccount;
		this.accounts = accounts;
	}


	public Account actor() {
		return accounts.findById(currentAccount.requireAccountId())
				.orElseThrow(() -> new AccessDeniedException("Tài khoản không hợp lệ."));
	}


	public void require(Role... roles) {
		if (!ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), roles)) {
			throw new AccessDeniedException("Bạn không có quyền thực hiện chức năng này.");
		}
	}


	public boolean financial() {
		return ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(),
				new Role[]{Role.CONSULTANT, Role.ACCOUNTANT});
	}


	public UUID customerScope() {
		if (financial()) {
			return null;
		}
		require(Role.CUSTOMER);
		return customer().getId();
	}


	public Customer customer() {
		Customer customer = actor().getCustomer();
		if (customer == null) {
			throw new AccessDeniedException("Tài khoản chưa liên kết hồ sơ khách hàng.");
		}
		return customer;
	}
}
