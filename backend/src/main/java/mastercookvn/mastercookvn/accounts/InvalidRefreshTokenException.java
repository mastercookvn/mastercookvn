package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InvalidRefreshTokenException extends ApplicationException {
	public InvalidRefreshTokenException() {
		super(Kind.UNAUTHENTICATED, "INVALID_REFRESH_TOKEN",
				"Thông tin làm mới đăng nhập không hợp lệ hoặc đã hết hạn.");
	}
}
