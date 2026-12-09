package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AccountPhoneConflictException extends ApplicationException {
	public AccountPhoneConflictException() {
		super(Kind.CONFLICT, "ACCOUNT_PHONE_CONFLICT", "Số điện thoại hoặc hồ sơ đã được liên kết với một tài khoản.");
	}
}
