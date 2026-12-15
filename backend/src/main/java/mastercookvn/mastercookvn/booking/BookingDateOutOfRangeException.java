package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class BookingDateOutOfRangeException extends ApplicationException {
	/** @param mealIndex zero-based position of the meal in the request or order */
	public BookingDateOutOfRangeException(int mealIndex, int minimumDays, int maximumDays) {
		super(Kind.INVALID_INPUT, "BOOKING_DATE_OUT_OF_RANGE", "Bữa " + (mealIndex + 1) + ": " + "ngày tổ chức phải cách hôm nay từ %d đến %d ngày.".formatted(minimumDays, maximumDays), Map.of("mealIndex", mealIndex));
	}
}
