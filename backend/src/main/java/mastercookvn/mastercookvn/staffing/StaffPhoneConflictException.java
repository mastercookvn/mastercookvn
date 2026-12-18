package mastercookvn.mastercookvn.staffing;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class StaffPhoneConflictException extends ApplicationException {
	public StaffPhoneConflictException() {
		super(Kind.CONFLICT, "STAFF_PHONE_CONFLICT", "Số điện thoại đã được dùng cho hồ sơ nhân sự khác.");
	}
}
