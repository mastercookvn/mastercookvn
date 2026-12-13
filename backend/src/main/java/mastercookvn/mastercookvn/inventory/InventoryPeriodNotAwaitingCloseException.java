package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InventoryPeriodNotAwaitingCloseException extends ApplicationException {
	public InventoryPeriodNotAwaitingCloseException() {
		super(Kind.CONFLICT, "INVENTORY_PERIOD_NOT_AWAITING_CLOSE", "Kỳ kiểm kê chưa ở trạng thái chờ chốt.");
	}
}
