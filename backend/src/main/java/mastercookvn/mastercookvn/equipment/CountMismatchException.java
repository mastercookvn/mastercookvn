package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class CountMismatchException extends ApplicationException {
	public CountMismatchException() {
		super(Kind.INVALID_INPUT, "EQUIPMENT_COUNT_MISMATCH",
				"Tốt + hư + mất phải bằng số đã xuất và số khách chịu không vượt hư + mất.");
	}
}
