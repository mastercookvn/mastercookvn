package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AlreadyAuthenticatedException extends ApplicationException {
	public AlreadyAuthenticatedException() {
		super(Kind.CONFLICT, "ALREADY_AUTHENTICATED", "Vui lòng đăng xuất trước khi đăng ký tài khoản mới.");
	}
}
