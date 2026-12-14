package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class ManualEquipmentNotAllowedException extends ApplicationException {
	public ManualEquipmentNotAllowedException() {
		super(Kind.INVALID_INPUT, "MANUAL_EQUIPMENT_NOT_ALLOWED", "Chỉ nhập tay số lượng cho loại dụng cụ tính theo bữa (đồ cồng kềnh).");
	}
}
