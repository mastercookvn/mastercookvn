package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class MealNotFoundException extends ApplicationException {
	public MealNotFoundException() {
		super(Kind.NOT_FOUND, "MEAL_NOT_FOUND", "Không tìm thấy bữa tiệc.");
	}
}
