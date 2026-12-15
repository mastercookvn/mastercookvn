package mastercookvn.mastercookvn.booking;

import java.util.Map;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.application.ApplicationException;

/**
 * The phone number already belongs to a profile with another name. The existing profile is returned so the consultant
 * can confirm it is the same person (by resending with its id) instead of creating a second profile.
 */
public final class CustomerNameMismatchException extends ApplicationException {
	public CustomerNameMismatchException(Customer existing) {
		super(Kind.CONFLICT, "CUSTOMER_NAME_MISMATCH",
				"Số điện thoại đã thuộc hồ sơ khách \"" + existing.getName() + "\". Hãy xác nhận đúng người trước khi đặt hộ.",
				Map.of("existingCustomerId", existing.getId(), "existingCustomerName", existing.getName()));
	}
}
