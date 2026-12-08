package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InactiveDishCategoryException extends ApplicationException {
	public InactiveDishCategoryException() {
		super(Kind.CONFLICT, "INACTIVE_DISH_CATEGORY", "Loại món đã ngưng sử dụng, không thể đưa món vào loại này.");
	}
}
