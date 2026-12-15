package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class MealTimeRangeInvalidException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public MealTimeRangeInvalidException(int mealIndex) {
		super(Kind.INVALID_INPUT, "MEAL_TIME_RANGE_INVALID", "Bữa " + (mealIndex + 1) + ": giờ kết thúc phải sau giờ bắt đầu.", Map.of("mealIndex", mealIndex));
	}
}
