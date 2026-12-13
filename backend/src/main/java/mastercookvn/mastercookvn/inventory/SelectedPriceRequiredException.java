package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class SelectedPriceRequiredException extends ApplicationException {
	public SelectedPriceRequiredException() {
		super(Kind.INVALID_INPUT, "SELECTED_PRICE_REQUIRED", "Cần nhập giá khi chỉnh giá đề xuất.");
	}
}
