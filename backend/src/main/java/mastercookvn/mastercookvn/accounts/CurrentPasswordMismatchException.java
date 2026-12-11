package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class CurrentPasswordMismatchException extends ApplicationException {
	public CurrentPasswordMismatchException() {
		super(Kind.INVALID_INPUT, "CURRENT_PASSWORD_MISMATCH", "Mật khẩu hiện tại không đúng.");
	}
}
