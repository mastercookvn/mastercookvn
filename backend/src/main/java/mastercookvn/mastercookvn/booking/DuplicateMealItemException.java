package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class DuplicateMealItemException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public DuplicateMealItemException(int mealIndex) {
		super(Kind.INVALID_INPUT, "DUPLICATE_MEAL_ITEM", "Bữa " + (mealIndex + 1) + ": một món hoặc dịch vụ được chọn nhiều lần.", Map.of("mealIndex", mealIndex));
	}
}
