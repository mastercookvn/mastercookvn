package mastercookvn.mastercookvn.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import mastercookvn.mastercookvn.settings.PricingParameters;
import org.junit.jupiter.api.Test;

class RecipePricingTest {
	private static final PricingParameters DEFAULT_PARAMETERS = new PricingParameters(new BigDecimal("0.35"),
			new BigDecimal("500"));


	@Test
	void suggestsPriceFromDocumentedExample() {
		assertThat(RecipePricing.suggestedPrice(new BigDecimal("70000"), DEFAULT_PARAMETERS))
				.isEqualByComparingTo("200000");
	}


	@Test
	void roundsExactHalfOfRoundingUnitUp() {
		assertThat(RecipePricing.suggestedPrice(new BigDecimal("70087.5"), DEFAULT_PARAMETERS))
				.isEqualByComparingTo("200500");
	}


	@Test
	void roundsBelowHalfOfRoundingUnitDown() {
		assertThat(RecipePricing.suggestedPrice(new BigDecimal("70087.15"), DEFAULT_PARAMETERS))
				.isEqualByComparingTo("200000");
	}


	@Test
	void roundsAboveHalfOfRoundingUnitUp() {
		assertThat(RecipePricing.suggestedPrice(new BigDecimal("70087.85"), DEFAULT_PARAMETERS))
				.isEqualByComparingTo("200500");
	}


	@Test
	void keepsLineCostsExactUntilFinalRounding() {
		BigDecimal fishCost = new BigDecimal("1.500000").multiply(new BigDecimal("12345.678901"));
		BigDecimal saltCost = new BigDecimal("0.250000").multiply(new BigDecimal("3.000000"));

		BigDecimal estimatedCost = RecipePricing.estimatedCost(List.of(fishCost, saltCost));

		assertThat(estimatedCost).isEqualByComparingTo("18519.2683515");
		assertThat(RecipePricing.suggestedPrice(estimatedCost, DEFAULT_PARAMETERS)).isEqualByComparingTo("53000");
	}


	@Test
	void usesConfiguredParameters() {
		PricingParameters parameters = new PricingParameters(new BigDecimal("0.30"), new BigDecimal("1000"));

		assertThat(RecipePricing.suggestedPrice(new BigDecimal("70000"), parameters)).isEqualByComparingTo("233000");
	}


	@Test
	void hasNoCostOrSuggestedPriceWithoutRecipeLines() {
		BigDecimal estimatedCost = RecipePricing.estimatedCost(List.of());

		assertThat(estimatedCost).isNull();
		assertThat(RecipePricing.suggestedPrice(estimatedCost, DEFAULT_PARAMETERS)).isNull();
	}


	@Test
	void suggestsZeroForFreeIngredients() {
		BigDecimal estimatedCost = RecipePricing.estimatedCost(List.of(BigDecimal.ZERO));

		assertThat(RecipePricing.suggestedPrice(estimatedCost, DEFAULT_PARAMETERS)).isEqualByComparingTo("0");
	}


	@Test
	void roundsDisplayedCostToWholeDong() {
		assertThat(RecipePricing.toWholeDong(new BigDecimal("1500.5"))).isEqualByComparingTo("1501");
		assertThat(RecipePricing.toWholeDong(new BigDecimal("1500.49"))).isEqualByComparingTo("1500");
		assertThat(RecipePricing.toWholeDong(null)).isNull();
	}


	@Test
	void rejectsInvalidParameters() {
		assertThatThrownBy(() -> new PricingParameters(BigDecimal.ZERO, new BigDecimal("500")))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PricingParameters(new BigDecimal("0.35"), new BigDecimal("500.5")))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
