package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class CustomerProfileConflictException extends ApplicationException {
	public CustomerProfileConflictException() {
		super(Kind.CONFLICT, "CUSTOMER_PROFILE_CONFLICT",
				"Thông tin đăng ký chưa phù hợp. Vui lòng liên hệ nhân viên để được hỗ trợ.");
	}
}
