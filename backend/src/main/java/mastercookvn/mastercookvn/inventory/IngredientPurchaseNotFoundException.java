package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class IngredientPurchaseNotFoundException extends ApplicationException {
	public IngredientPurchaseNotFoundException() {
		super(Kind.NOT_FOUND, "INGREDIENT_PURCHASE_NOT_FOUND", "Không tìm thấy phiếu nhập nguyên liệu.");
	}
}
