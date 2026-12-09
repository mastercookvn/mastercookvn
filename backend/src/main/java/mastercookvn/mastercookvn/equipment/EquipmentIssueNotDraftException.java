package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentIssueNotDraftException extends ApplicationException {
	public EquipmentIssueNotDraftException() {
		super(Kind.CONFLICT, "EQUIPMENT_ISSUE_NOT_DRAFT", "Chỉ phiếu xuất nháp mới được sửa hoặc hủy.");
	}
}
