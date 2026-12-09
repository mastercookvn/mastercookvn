package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class LastBranchManagerException extends ApplicationException {
	public LastBranchManagerException() {
		super(Kind.CONFLICT, "LAST_BRANCH_MANAGER", "Phải còn ít nhất một quản lý cơ sở đang hoạt động.");
	}
}
