package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DuplicateRecipeIngredientException extends ApplicationException {
	public DuplicateRecipeIngredientException() {
		super(Kind.INVALID_INPUT, "DUPLICATE_RECIPE_INGREDIENT",
				"Mỗi nguyên liệu chỉ được khai báo một lần trong định lượng món.");
	}
}
