package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class UnavailableDishInMenuSetException extends ApplicationException {
	public UnavailableDishInMenuSetException() {
		super(Kind.CONFLICT, "UNAVAILABLE_DISH_IN_MENU_SET",
				"Không thể thêm vào set món đã ngưng phục vụ hoặc thuộc loại món đã ngưng.");
	}
}
