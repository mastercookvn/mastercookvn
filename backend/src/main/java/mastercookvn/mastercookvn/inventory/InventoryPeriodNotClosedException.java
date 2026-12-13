package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InventoryPeriodNotClosedException extends ApplicationException {
	public InventoryPeriodNotClosedException() {
		super(Kind.CONFLICT, "INVENTORY_PERIOD_NOT_CLOSED", "Kỳ kiểm kê chưa chốt.");
	}
}
