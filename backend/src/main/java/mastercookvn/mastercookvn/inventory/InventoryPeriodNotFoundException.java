package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InventoryPeriodNotFoundException extends ApplicationException {
	public InventoryPeriodNotFoundException() {
		super(Kind.NOT_FOUND, "INVENTORY_PERIOD_NOT_FOUND", "Không tìm thấy kỳ kiểm kê của tháng này.");
	}
}
