package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class LaterInventoryPeriodClosedException extends ApplicationException {
	public LaterInventoryPeriodClosedException() {
		super(Kind.CONFLICT, "LATER_INVENTORY_PERIOD_CLOSED", "Chỉ mở lại được kỳ đã chốt gần nhất.");
	}
}
