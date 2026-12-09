package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InternalRoleRequiredException extends ApplicationException {
	public InternalRoleRequiredException() {
		super(Kind.INVALID_INPUT, "INTERNAL_ROLE_REQUIRED",
				"Chỉ được gán vai trò nội bộ, không gán vai trò khách hàng.");
	}
}
