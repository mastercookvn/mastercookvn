package mastercookvn.mastercookvn.inventory;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class ClosingQuantityExceedsAvailableException extends ApplicationException {
	public ClosingQuantityExceedsAvailableException(String ingredientName) {
		super(Kind.INVALID_INPUT, "CLOSING_QUANTITY_EXCEEDS_AVAILABLE",
				ingredientName + ": lượng tồn cuối không được vượt tồn đầu cộng lượng nhập.");
	}
}
