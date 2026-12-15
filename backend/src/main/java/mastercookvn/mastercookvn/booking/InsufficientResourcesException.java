package mastercookvn.mastercookvn.booking;

import java.util.List;
import java.util.Map;
import mastercookvn.mastercookvn.application.ApplicationException;

/** Equipment or staff is actually short for at least one meal; the order is not accepted, not even in part. */
public final class InsufficientResourcesException extends ApplicationException {
	public InsufficientResourcesException(List<String> shortages) {
		super(Kind.CONFLICT, "INSUFFICIENT_RESOURCES",
				"Không đủ tài nguyên để nhận đơn: " + String.join("; ", shortages) + ".",
				Map.of("shortages", List.copyOf(shortages)));
	}
}
