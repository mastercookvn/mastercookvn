package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class MealSurveyMissingException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public MealSurveyMissingException(int mealIndex) {
		super(Kind.CONFLICT, "MEAL_SURVEY_MISSING", "Bữa " + (mealIndex + 1) + ": chưa có khảo sát địa điểm.", Map.of("mealIndex", mealIndex));
	}
}
