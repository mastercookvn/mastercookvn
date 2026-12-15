package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class DishUnavailableException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public DishUnavailableException(int mealIndex) {
		super(Kind.INVALID_INPUT, "DISH_UNAVAILABLE", "Bữa " + (mealIndex + 1) + ": có món không tồn tại hoặc đã ngưng phục vụ.", Map.of("mealIndex", mealIndex));
	}
}
