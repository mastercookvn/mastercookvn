package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import java.util.Objects;

public record PricingParameters(BigDecimal targetFoodCost, BigDecimal moneyRoundingUnit) {
	public PricingParameters {
		Objects.requireNonNull(targetFoodCost, "targetFoodCost");
		Objects.requireNonNull(moneyRoundingUnit, "moneyRoundingUnit");
		if (targetFoodCost.signum() <= 0) {
			throw new IllegalArgumentException("targetFoodCost must be positive: " + targetFoodCost);
		}
		if (moneyRoundingUnit.signum() <= 0 || moneyRoundingUnit.stripTrailingZeros().scale() > 0) {
			throw new IllegalArgumentException("moneyRoundingUnit must be a positive integer: " + moneyRoundingUnit);
		}
	}
}
