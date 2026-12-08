package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class IngredientUnitChangeNotAllowedException extends ApplicationException {
	public IngredientUnitChangeNotAllowedException() {
		super(Kind.CONFLICT, "INGREDIENT_UNIT_CHANGE_NOT_ALLOWED",
				"Không được đổi đơn vị chuẩn của nguyên liệu; hãy tạo nguyên liệu mới.");
	}
}
