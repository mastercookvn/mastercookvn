package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InventoryPeriodClosedException extends ApplicationException {
	public InventoryPeriodClosedException() {
		super(Kind.CONFLICT, "INVENTORY_PERIOD_CLOSED",
				"Kỳ kiểm kê của tháng này đã chốt; cần mở lại kỳ trước khi sửa.");
	}
}
