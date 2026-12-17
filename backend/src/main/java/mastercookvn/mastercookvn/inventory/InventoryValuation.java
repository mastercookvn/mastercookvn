package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Monthly weighted-average valuation. Money results are whole VND; the average
 * unit price keeps 6 decimals.
 */
final class InventoryValuation {
	static final int PRICE_SCALE = 6;

	static final int FOOD_COST_SCALE = 8;

	private InventoryValuation() {
	}


	record Result(BigDecimal averageUnitPrice, BigDecimal closingValue, BigDecimal consumptionCost) {
	}

	record Stock(BigDecimal quantity, BigDecimal value) {
	}


	static BigDecimal lineAmount(BigDecimal quantity, BigDecimal unitPrice) {
		return quantity.multiply(unitPrice).setScale(0, RoundingMode.HALF_UP);
	}


	static Result value(Stock opening, Stock purchased, BigDecimal closingQuantity) {
		BigDecimal availableQuantity = opening.quantity().add(purchased.quantity());
		BigDecimal availableValue = opening.value().add(purchased.value());
		if (availableQuantity.signum() == 0) {
			return new Result(BigDecimal.ZERO.setScale(PRICE_SCALE), BigDecimal.ZERO, availableValue);
		}
		BigDecimal average = availableValue.divide(availableQuantity, PRICE_SCALE, RoundingMode.HALF_UP);
		// Value from the exact ratio, not the rounded average, so closing value never
		// exceeds what was available.
		BigDecimal closingValue = availableValue.multiply(closingQuantity).divide(availableQuantity, 0,
				RoundingMode.HALF_UP);
		return new Result(average, closingValue, availableValue.subtract(closingValue));
	}


	static BigDecimal foodCost(BigDecimal consumptionCost, BigDecimal dishRevenue) {
		if (dishRevenue.signum() == 0) {
			return null;
		}
		return consumptionCost.divide(dishRevenue, FOOD_COST_SCALE, RoundingMode.HALF_UP);
	}
}
