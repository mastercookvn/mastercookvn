package mastercookvn.mastercookvn.persistence;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class InvalidSortException extends ApplicationException {
	public InvalidSortException() {
		super(Kind.INVALID_INPUT, "INVALID_SORT", "Tiêu chí sắp xếp không hợp lệ.");
	}
}
