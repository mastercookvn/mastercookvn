package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DishCategoryNotFoundException extends ApplicationException {
	public DishCategoryNotFoundException() {
		super(Kind.NOT_FOUND, "DISH_CATEGORY_NOT_FOUND", "Không tìm thấy loại món.");
	}
}
