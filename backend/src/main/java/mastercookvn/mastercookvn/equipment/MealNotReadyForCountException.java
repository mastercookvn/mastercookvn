package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class MealNotReadyForCountException extends ApplicationException {
	public MealNotReadyForCountException() {
		super(Kind.CONFLICT, "MEAL_NOT_READY_FOR_COUNT",
				"Bữa tiệc chưa ở trạng thái chờ kiểm đếm hoặc đã hủy sau khi xuất.");
	}
}
