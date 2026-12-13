package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InventoryCountIncompleteException extends ApplicationException {
	public InventoryCountIncompleteException() {
		super(Kind.CONFLICT, "INVENTORY_COUNT_INCOMPLETE", "Còn nguyên liệu chưa nhập lượng tồn cuối kỳ.");
	}
}
