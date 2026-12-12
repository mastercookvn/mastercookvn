package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class BootstrapAdminDeniedException extends ApplicationException {
	public BootstrapAdminDeniedException() {
		super(Kind.CONFLICT, "BOOTSTRAP_ADMIN_DENIED", "Không thể thực hiện thao tác khởi tạo hoặc khôi phục quản lý.");
	}
}
