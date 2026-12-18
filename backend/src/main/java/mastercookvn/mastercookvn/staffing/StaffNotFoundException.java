package mastercookvn.mastercookvn.staffing;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class StaffNotFoundException extends ApplicationException {
	public StaffNotFoundException() {
		super(Kind.NOT_FOUND, "STAFF_NOT_FOUND", "Không tìm thấy hồ sơ nhân sự.");
	}
}
