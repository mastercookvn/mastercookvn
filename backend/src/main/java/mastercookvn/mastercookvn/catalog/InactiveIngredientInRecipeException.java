package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InactiveIngredientInRecipeException extends ApplicationException {
	public InactiveIngredientInRecipeException() {
		super(Kind.CONFLICT, "INACTIVE_INGREDIENT_IN_RECIPE",
				"Không thể dùng nguyên liệu đã ngưng cho định lượng mới.");
	}
}
