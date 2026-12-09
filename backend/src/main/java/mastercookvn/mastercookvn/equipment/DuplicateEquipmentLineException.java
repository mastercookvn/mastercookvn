package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DuplicateEquipmentLineException extends ApplicationException {
	public DuplicateEquipmentLineException() {
		super(Kind.INVALID_INPUT, "DUPLICATE_EQUIPMENT_LINE", "Mỗi loại dụng cụ chỉ được xuất hiện một lần.");
	}
}
