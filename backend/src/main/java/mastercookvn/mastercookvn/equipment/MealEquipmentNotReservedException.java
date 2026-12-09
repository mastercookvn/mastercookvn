package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class MealEquipmentNotReservedException extends ApplicationException {
	public MealEquipmentNotReservedException() {
		super(Kind.CONFLICT, "MEAL_EQUIPMENT_NOT_RESERVED", "Bữa tiệc chưa có dụng cụ được giữ.");
	}
}
