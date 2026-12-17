package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Proposed ingredient price from the 30 days before the start of the month:
 * three 10-day intervals weighted 1.5, 1.5 and 2 from oldest to newest,
 * quantity-weighted, rounded once to whole VND.
 */
final class WeightedPurchasePrice {
	static final int WINDOW_DAYS = 30;

	private static final int INTERVAL_DAYS = 10;

	private static final List<BigDecimal> WEIGHTS = List.of(new BigDecimal("1.5"), new BigDecimal("1.5"),
			new BigDecimal("2"));

	private WeightedPurchasePrice() {
	}


	record Purchase(OffsetDateTime enteredAt, BigDecimal quantity, BigDecimal unitPrice) {
	}


	static BigDecimal proposedPrice(OffsetDateTime windowStart, List<Purchase> purchases) {
		BigDecimal weightedValue = BigDecimal.ZERO;
		BigDecimal weightedQuantity = BigDecimal.ZERO;
		for (Purchase purchase : purchases) {
			long interval = Duration.between(windowStart, purchase.enteredAt()).toDays() / INTERVAL_DAYS;
			BigDecimal weight = WEIGHTS.get((int) Math.clamp(interval, 0, WEIGHTS.size() - 1));
			BigDecimal quantity = purchase.quantity().multiply(weight);
			weightedQuantity = weightedQuantity.add(quantity);
			weightedValue = weightedValue.add(quantity.multiply(purchase.unitPrice()));
		}
		return weightedValue.divide(weightedQuantity, 0, RoundingMode.HALF_UP);
	}
}
