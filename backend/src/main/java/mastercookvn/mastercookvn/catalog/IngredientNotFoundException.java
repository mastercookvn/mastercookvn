package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class IngredientNotFoundException extends ApplicationException {
	public IngredientNotFoundException() {
		super(Kind.NOT_FOUND, "INGREDIENT_NOT_FOUND", "Không tìm thấy nguyên liệu.");
	}
}
