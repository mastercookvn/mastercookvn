package mastercookvn.mastercookvn.catalog;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InactiveCatalogFilterForbiddenException extends ApplicationException {
	public InactiveCatalogFilterForbiddenException() {
		super(Kind.FORBIDDEN, "INACTIVE_CATALOG_FILTER_FORBIDDEN",
				"Chỉ quản lý cơ sở được xem danh mục đã ngưng sử dụng.");
	}
}
