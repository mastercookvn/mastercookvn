package mastercookvn.mastercookvn.payments;

import mastercookvn.mastercookvn.application.ApplicationException;

public class PaymentValidationException extends ApplicationException {
	public PaymentValidationException(String message) {
		super(Kind.INVALID_INPUT, "INVALID_PAYMENT", message);
	}
}
