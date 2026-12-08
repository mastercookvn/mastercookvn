package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class ServiceNotFoundException extends ApplicationException {
	public ServiceNotFoundException() {
		super(Kind.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ.");
	}
}
