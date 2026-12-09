package mastercookvn.mastercookvn.equipment;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class DamageQuantityExceededException extends ApplicationException {
	public DamageQuantityExceededException() {
		super(Kind.CONFLICT, "DAMAGE_QUANTITY_EXCEEDED", "Số lượng vượt quá lượng hư hiện có.");
	}
}
