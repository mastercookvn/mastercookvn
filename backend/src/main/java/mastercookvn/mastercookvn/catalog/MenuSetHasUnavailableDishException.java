package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class MenuSetHasUnavailableDishException extends ApplicationException {
	public MenuSetHasUnavailableDishException() {
		super(Kind.CONFLICT, "MENU_SET_HAS_UNAVAILABLE_DISH",
				"Set đang chứa món đã ngưng phục vụ hoặc thuộc loại món đã ngưng, cần bỏ món đó trước khi bật phục vụ.");
	}
}
