package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentPurchaseNotFoundException extends ApplicationException {
	public EquipmentPurchaseNotFoundException() {
		super(Kind.NOT_FOUND, "EQUIPMENT_PURCHASE_NOT_FOUND", "Không tìm thấy phiếu nhập dụng cụ.");
	}
}
