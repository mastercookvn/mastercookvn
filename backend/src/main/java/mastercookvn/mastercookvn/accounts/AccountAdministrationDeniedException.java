package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AccountAdministrationDeniedException extends ApplicationException {
	public AccountAdministrationDeniedException() {
		super(Kind.FORBIDDEN, "ACCOUNT_ADMINISTRATION_FORBIDDEN", "Bạn không có quyền quản lý tài khoản.");
	}
}
