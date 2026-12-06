package mastercookvn.mastercookvn.settings;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class PricingSettingsTest {
	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(PricingSettings.class);

	@Test
	void readsPricingParametersFromConfiguration() {
		runner.withPropertyValues("app.business-defaults.target-food-cost=0.35",
				"app.business-defaults.money-rounding-unit=500").run(context -> {
					PricingParameters parameters = context.getBean(PricingSettings.class).current();
					assertThat(parameters.targetFoodCost()).isEqualByComparingTo("0.35");
					assertThat(parameters.moneyRoundingUnit()).isEqualByComparingTo("500");
				});
	}


	@Test
	void refusesToStartWithInvalidParameters() {
		runner.withPropertyValues("app.business-defaults.target-food-cost=0",
				"app.business-defaults.money-rounding-unit=500").run(context -> assertThat(context).hasFailed());
		runner.withPropertyValues("app.business-defaults.target-food-cost=0.35",
				"app.business-defaults.money-rounding-unit=500.5").run(context -> assertThat(context).hasFailed());
		runner.run(context -> assertThat(context).hasFailed());
	}
}
