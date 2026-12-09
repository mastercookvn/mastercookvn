package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentTypeNotFoundException extends ApplicationException {
	public EquipmentTypeNotFoundException() {
		super(Kind.NOT_FOUND, "EQUIPMENT_TYPE_NOT_FOUND", "Không tìm thấy loại dụng cụ.");
	}
}
