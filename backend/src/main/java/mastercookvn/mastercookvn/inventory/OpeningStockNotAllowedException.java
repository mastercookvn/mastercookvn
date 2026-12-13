package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class OpeningStockNotAllowedException extends ApplicationException {
	public OpeningStockNotAllowedException() {
		super(Kind.CONFLICT, "OPENING_STOCK_NOT_ALLOWED", "Chỉ nhập tồn ban đầu cho kỳ kiểm kê đầu tiên.");
	}
}
