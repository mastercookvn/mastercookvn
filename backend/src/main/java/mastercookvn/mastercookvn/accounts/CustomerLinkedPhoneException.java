package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class CustomerLinkedPhoneException extends ApplicationException {
	public CustomerLinkedPhoneException() {
		super(Kind.CONFLICT, "CUSTOMER_LINKED_PHONE",
				"Không đổi số điện thoại của tài khoản đã liên kết hồ sơ khách hàng.");
	}
}
