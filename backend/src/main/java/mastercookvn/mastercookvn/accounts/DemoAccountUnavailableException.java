package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public class DemoAccountUnavailableException extends ApplicationException {
	public DemoAccountUnavailableException() {
		super(Kind.CONFLICT, "DEMO_ACCOUNT_UNAVAILABLE",
				"Tài khoản demo không khả dụng, bị khóa hoặc không còn vai trò đã chọn.");
	}
}
