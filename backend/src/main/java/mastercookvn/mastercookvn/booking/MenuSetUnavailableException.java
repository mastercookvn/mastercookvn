package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class MenuSetUnavailableException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public MenuSetUnavailableException(int mealIndex) {
		super(Kind.INVALID_INPUT, "MENU_SET_UNAVAILABLE", "Bữa " + (mealIndex + 1) + ": set không tồn tại, đã ngưng hoặc có món đã ngưng phục vụ.", Map.of("mealIndex", mealIndex));
	}
}
