package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public class BookingConflictException extends ApplicationException {
	public BookingConflictException(String message) {
		super(Kind.CONFLICT, "BOOKING_CONFLICT", message);
	}
}
