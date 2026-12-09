package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentCountNotFoundException extends ApplicationException {
	public EquipmentCountNotFoundException() {
		super(Kind.NOT_FOUND, "EQUIPMENT_COUNT_NOT_FOUND", "Không tìm thấy biên bản kiểm đếm.");
	}
}
