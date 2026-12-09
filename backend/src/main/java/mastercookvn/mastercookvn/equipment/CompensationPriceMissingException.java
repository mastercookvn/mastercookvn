package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class CompensationPriceMissingException extends ApplicationException {
	public CompensationPriceMissingException() {
		super(Kind.CONFLICT, "COMPENSATION_PRICE_MISSING",
				"Bữa tiệc chưa có giá bồi thường đã chốt cho loại dụng cụ này.");
	}
}
