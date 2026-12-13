package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DuplicateInventoryIngredientException extends ApplicationException {
	public DuplicateInventoryIngredientException() {
		super(Kind.INVALID_INPUT, "DUPLICATE_INVENTORY_INGREDIENT", "Mỗi nguyên liệu chỉ được nhập một dòng.");
	}
}
