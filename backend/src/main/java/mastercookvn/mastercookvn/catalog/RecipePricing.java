package mastercookvn.mastercookvn.catalog;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import mastercookvn.mastercookvn.settings.PricingParameters;

final class RecipePricing {
	private RecipePricing() {
	}


	static BigDecimal estimatedCost(List<BigDecimal> lineCosts) {
		if (lineCosts.isEmpty()) {
			return null;
		}
		return lineCosts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
	}


	static BigDecimal suggestedPrice(BigDecimal estimatedCost, PricingParameters parameters) {
		if (estimatedCost == null) {
			return null;
		}
		BigDecimal roundingUnit = parameters.moneyRoundingUnit();
		BigDecimal costPerRoundingUnit = parameters.targetFoodCost().multiply(roundingUnit);
		return estimatedCost
				.divide(costPerRoundingUnit, 0, RoundingMode.HALF_UP)
				.multiply(roundingUnit);
	}


	static BigDecimal toWholeDong(BigDecimal amount) {
		return amount == null ? null : amount.setScale(0, RoundingMode.HALF_UP);
	}
}
