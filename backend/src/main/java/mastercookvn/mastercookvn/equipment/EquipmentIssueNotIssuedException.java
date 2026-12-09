package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentIssueNotIssuedException extends ApplicationException {
	public EquipmentIssueNotIssuedException() {
		super(Kind.CONFLICT, "EQUIPMENT_ISSUE_NOT_ISSUED", "Phiếu xuất chưa ở trạng thái đã xuất.");
	}
}
