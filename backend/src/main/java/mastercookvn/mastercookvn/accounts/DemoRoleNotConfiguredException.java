package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public class DemoRoleNotConfiguredException extends ApplicationException {
	public DemoRoleNotConfiguredException() {
		super(Kind.NOT_FOUND, "DEMO_ROLE_NOT_CONFIGURED", "Vai trò demo chưa được cấu hình.");
	}
}
