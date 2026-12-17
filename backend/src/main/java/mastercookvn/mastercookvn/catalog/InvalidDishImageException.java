package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InvalidDishImageException extends ApplicationException {
	public InvalidDishImageException() {
		super(Kind.INVALID_INPUT, "INVALID_DISH_IMAGE", "Nguồn ảnh món không hợp lệ.");
	}
}
