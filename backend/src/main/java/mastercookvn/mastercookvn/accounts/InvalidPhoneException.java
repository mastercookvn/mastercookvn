package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InvalidPhoneException extends ApplicationException {
	public InvalidPhoneException() {
		super(Kind.INVALID_INPUT, "INVALID_PHONE", "Số điện thoại không hợp lệ.");
	}
}
