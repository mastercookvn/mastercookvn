package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InvalidCredentialsException extends ApplicationException {
	public InvalidCredentialsException() {
		super(Kind.UNAUTHENTICATED, "INVALID_CREDENTIALS",
				"Số điện thoại hoặc mật khẩu không đúng, hoặc tài khoản đã bị khóa.");
	}
}
