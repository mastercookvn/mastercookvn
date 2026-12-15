package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class SetupTablesExceedServingTablesException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public SetupTablesExceedServingTablesException(int mealIndex) {
		super(Kind.INVALID_INPUT, "SETUP_TABLES_EXCEED_SERVING_TABLES", "Bữa " + (mealIndex + 1) + ": số bàn bố trí không được vượt số bàn ăn.", Map.of("mealIndex", mealIndex));
	}
}
