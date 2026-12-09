package mastercookvn.mastercookvn.equipment;

import java.util.List;
import mastercookvn.mastercookvn.application.ApplicationException;

public final class InsufficientEquipmentException extends ApplicationException {
	public InsufficientEquipmentException(List<String> shortageNames) {
		super(Kind.CONFLICT, "INSUFFICIENT_EQUIPMENT",
				"Không đủ dụng cụ sẵn sàng: " + String.join(", ", shortageNames) + ".");
	}
}
