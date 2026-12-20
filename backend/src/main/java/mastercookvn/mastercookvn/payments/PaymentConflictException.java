package mastercookvn.mastercookvn.payments;

import mastercookvn.mastercookvn.application.ApplicationException;

public class PaymentConflictException extends ApplicationException {
	public PaymentConflictException(String message) {
		super(Kind.CONFLICT, "PAYMENT_CONFLICT", message);
	}
}
