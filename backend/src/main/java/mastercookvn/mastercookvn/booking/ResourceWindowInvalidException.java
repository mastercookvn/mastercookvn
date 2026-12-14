package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class ResourceWindowInvalidException extends ApplicationException {
	public ResourceWindowInvalidException() {
		super(Kind.INVALID_INPUT, "RESOURCE_WINDOW_INVALID", "Khung dụng cụ phải bao phủ giờ phục vụ và thời gian vệ sinh sau khi thu hồi.");
	}
}
