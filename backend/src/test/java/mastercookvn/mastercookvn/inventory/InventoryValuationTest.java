package mastercookvn.mastercookvn.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class InventoryValuationTest {
	@Test
	void valuesClosingStockWithTheMonthlyWeightedAverage() {
		var result = InventoryValuation.value(
				new InventoryValuation.Stock(new BigDecimal("10"), new BigDecimal("600000")),
				new InventoryValuation.Stock(new BigDecimal("30"), new BigDecimal("2100000")), new BigDecimal("8"));

		assertThat(result.averageUnitPrice()).isEqualByComparingTo("67500");
		assertThat(result.closingValue()).isEqualByComparingTo("540000");
		assertThat(result.consumptionCost()).isEqualByComparingTo("2160000");
	}


	@Test
	void closingValueUsesTheExactRatioSoFullStockNeverExceedsWhatWasAvailable() {
		var result = InventoryValuation.value(new InventoryValuation.Stock(BigDecimal.ZERO, BigDecimal.ZERO),
				new InventoryValuation.Stock(new BigDecimal("3"), new BigDecimal("100")), new BigDecimal("3"));

		assertThat(result.averageUnitPrice()).isEqualByComparingTo("33.333333");
		assertThat(result.closingValue()).isEqualByComparingTo("100");
		assertThat(result.consumptionCost()).isZero();
	}


	@Test
	void zeroAvailableQuantityValuesAtZero() {
		var result = InventoryValuation.value(new InventoryValuation.Stock(BigDecimal.ZERO, BigDecimal.ZERO),
				new InventoryValuation.Stock(BigDecimal.ZERO, BigDecimal.ZERO), BigDecimal.ZERO);

		assertThat(result.averageUnitPrice()).isZero();
		assertThat(result.closingValue()).isZero();
		assertThat(result.consumptionCost()).isZero();
	}


	@Test
	void lineAmountRoundsHalfUpToWholeDong() {
		assertThat(InventoryValuation.lineAmount(new BigDecimal("333.333"), new BigDecimal("20")))
				.isEqualByComparingTo("6667");
		assertThat(InventoryValuation.lineAmount(new BigDecimal("0.025"), new BigDecimal("20")))
				.isEqualByComparingTo("1");
	}


	@Test
	void foodCostIsUndefinedWithoutRevenue() {
		assertThat(InventoryValuation.foodCost(new BigDecimal("2160000"), new BigDecimal("24000000")))
				.isEqualByComparingTo("0.09");
		assertThat(InventoryValuation.foodCost(new BigDecimal("2160000"), BigDecimal.ZERO)).isNull();
	}
}
