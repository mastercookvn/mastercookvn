package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentCountConfirmedException extends ApplicationException {
	public EquipmentCountConfirmedException() {
		super(Kind.CONFLICT, "EQUIPMENT_COUNT_CONFIRMED", "Biên bản kiểm đếm đã xác nhận, không thể ghi đè.");
	}
}
