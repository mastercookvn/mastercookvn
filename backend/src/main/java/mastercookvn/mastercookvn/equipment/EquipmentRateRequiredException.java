package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentRateRequiredException extends ApplicationException {
	public EquipmentRateRequiredException() {
		super(Kind.INVALID_INPUT, "EQUIPMENT_RATE_REQUIRED", "Định mức là bắt buộc trừ khi cơ sở tính là nhập tay.");
	}
}
