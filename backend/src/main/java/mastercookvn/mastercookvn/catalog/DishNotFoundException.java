package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DishNotFoundException extends ApplicationException {
	public DishNotFoundException() {
		super(Kind.NOT_FOUND, "DISH_NOT_FOUND", "Không tìm thấy món.");
	}
}
