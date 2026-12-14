package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class ServingTablesBelowMinimumException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public ServingTablesBelowMinimumException(int mealIndex, int minimumTables) {
		super(Kind.INVALID_INPUT, "SERVING_TABLES_BELOW_MINIMUM", "Bữa " + (mealIndex + 1) + ": " + "số bàn ăn phải từ %d bàn trở lên.".formatted(minimumTables), Map.of("mealIndex", mealIndex));
	}
}
