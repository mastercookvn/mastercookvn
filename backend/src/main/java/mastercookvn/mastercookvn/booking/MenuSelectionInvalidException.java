package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class MenuSelectionInvalidException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public MenuSelectionInvalidException(int mealIndex) {
		super(Kind.INVALID_INPUT, "MENU_SELECTION_INVALID", "Bữa " + (mealIndex + 1) + ": chọn đúng một set hoặc ít nhất một món tự chọn.", Map.of("mealIndex", mealIndex));
	}
}
