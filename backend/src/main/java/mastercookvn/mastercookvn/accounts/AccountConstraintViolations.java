package mastercookvn.mastercookvn.accounts;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

final class AccountConstraintViolations {
	private AccountConstraintViolations() {
	}


	static RuntimeException translate(DataIntegrityViolationException failure) {
		Throwable cause = failure;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation) {
				String constraint = violation.getConstraintName();
				if ("accounts_phone_key".equals(constraint) || "accounts_customer_id_key".equals(constraint)) {
					return new AccountPhoneConflictException();
				}
				if ("accounts_staff_id_key".equals(constraint)) {
					return new AccountStaffConflictException();
				}
			}
			cause = cause.getCause();
		}
		return failure;
	}
}
