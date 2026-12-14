package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class CustomerProfileRequiredException extends ApplicationException {
	public CustomerProfileRequiredException() {
		super(Kind.FORBIDDEN, "CUSTOMER_PROFILE_REQUIRED", "Tài khoản chưa liên kết hồ sơ khách hàng nên không thể tự đặt tiệc.");
	}
}
