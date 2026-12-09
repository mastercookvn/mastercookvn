package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentIssueNotFoundException extends ApplicationException {
	public EquipmentIssueNotFoundException() {
		super(Kind.NOT_FOUND, "EQUIPMENT_ISSUE_NOT_FOUND", "Không tìm thấy phiếu xuất dụng cụ.");
	}
}
