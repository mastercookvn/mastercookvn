package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public class BookingNotFoundException extends ApplicationException {
	public BookingNotFoundException() {
		super(Kind.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn hoặc bữa tiệc.");
	}
}
