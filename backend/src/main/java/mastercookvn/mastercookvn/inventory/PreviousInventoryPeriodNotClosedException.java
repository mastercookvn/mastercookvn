package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class PreviousInventoryPeriodNotClosedException extends ApplicationException {
	public PreviousInventoryPeriodNotClosedException() {
		super(Kind.CONFLICT, "PREVIOUS_INVENTORY_PERIOD_NOT_CLOSED",
				"Kỳ tháng trước chưa chốt nên chưa có tồn đầu kỳ.");
	}
}
