package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DuplicateMenuSetDishException extends ApplicationException {
	public DuplicateMenuSetDishException() {
		super(Kind.INVALID_INPUT, "DUPLICATE_MENU_SET_DISH", "Mỗi món chỉ được chọn một lần trong set.");
	}
}
