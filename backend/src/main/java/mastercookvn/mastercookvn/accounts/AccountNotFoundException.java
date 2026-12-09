package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AccountNotFoundException extends ApplicationException {
	public AccountNotFoundException() {
		super(Kind.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Không tìm thấy tài khoản.");
	}
}
