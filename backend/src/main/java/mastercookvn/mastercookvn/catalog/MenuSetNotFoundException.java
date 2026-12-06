package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class MenuSetNotFoundException extends ApplicationException {
	public MenuSetNotFoundException() {
		super(Kind.NOT_FOUND, "MENU_SET_NOT_FOUND", "Không tìm thấy set thực đơn.");
	}
}
