package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class PurchaseUnitMismatchException extends ApplicationException {
	public PurchaseUnitMismatchException(String ingredientName) {
		super(Kind.INVALID_INPUT, "PURCHASE_UNIT_MISMATCH",
				ingredientName + ": đơn vị phải trùng đơn vị chuẩn của nguyên liệu.");
	}
}
