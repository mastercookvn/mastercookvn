package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DishImageNotFoundException extends ApplicationException {
	public DishImageNotFoundException() {
		super(Kind.NOT_FOUND, "DISH_IMAGE_NOT_FOUND", "Không tìm thấy ảnh món.");
	}
}
