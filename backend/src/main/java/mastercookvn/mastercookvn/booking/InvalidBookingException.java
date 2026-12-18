package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public class InvalidBookingException extends ApplicationException {
	public InvalidBookingException(String message) {
		super(Kind.INVALID_INPUT, "INVALID_BOOKING", message);
	}
}
