package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class ServiceUnavailableException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public ServiceUnavailableException(int mealIndex) {
		super(Kind.INVALID_INPUT, "SERVICE_UNAVAILABLE", "Bữa " + (mealIndex + 1) + ": có dịch vụ không tồn tại hoặc đã ngưng.", Map.of("mealIndex", mealIndex));
	}
}
