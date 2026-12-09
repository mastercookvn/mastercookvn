package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AccountStaffConflictException extends ApplicationException {
	public AccountStaffConflictException() {
		super(Kind.CONFLICT, "ACCOUNT_STAFF_CONFLICT", "Hồ sơ nhân sự đã được liên kết với một tài khoản.");
	}
}
