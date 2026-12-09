package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class EquipmentMealNotFoundException extends ApplicationException {
	public EquipmentMealNotFoundException() {
		super(Kind.NOT_FOUND, "MEAL_NOT_FOUND", "Không tìm thấy bữa tiệc.");
	}
}
