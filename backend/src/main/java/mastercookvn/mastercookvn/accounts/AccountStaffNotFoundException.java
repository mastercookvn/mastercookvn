package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AccountStaffNotFoundException extends ApplicationException {
	public AccountStaffNotFoundException() {
		super(Kind.NOT_FOUND, "ACCOUNT_STAFF_NOT_FOUND", "Không tìm thấy hồ sơ nhân sự.");
	}
}
