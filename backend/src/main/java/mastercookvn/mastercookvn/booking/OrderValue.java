package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.util.UUID;

/** Current value of an order: the sum of the prices of its meals that are not cancelled. */
public record OrderValue(UUID orderId, BigDecimal total) {
}
