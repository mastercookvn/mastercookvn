package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class ResourcePlanMissingException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public ResourcePlanMissingException(int mealIndex) {
		super(Kind.CONFLICT, "RESOURCE_PLAN_MISSING", "Bữa " + (mealIndex + 1) + ": chưa nhập khung sử dụng dụng cụ và nhân sự dự kiến.", Map.of("mealIndex", mealIndex));
	}
}
