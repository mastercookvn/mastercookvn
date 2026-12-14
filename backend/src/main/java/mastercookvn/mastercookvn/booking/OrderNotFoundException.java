package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class OrderNotFoundException extends ApplicationException {
	public OrderNotFoundException() {
		super(Kind.NOT_FOUND, "ORDER_NOT_FOUND", "Không tìm thấy đơn đặt tiệc.");
	}
}
