package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class OrderNotPendingException extends ApplicationException {
	public OrderNotPendingException() {
		super(Kind.CONFLICT, "ORDER_NOT_PENDING", "Đơn không còn ở trạng thái chờ xử lý.");
	}
}
