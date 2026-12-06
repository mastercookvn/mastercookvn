package mastercookvn.mastercookvn.settings;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(BusinessDefaults.class)
public class PricingSettings {
	private final PricingParameters parameters;

	public PricingSettings(BusinessDefaults defaults) {
		// Temporary source until business_settings has a seeded row (UC-DM-07).
		this.parameters = new PricingParameters(defaults.targetFoodCost(), defaults.moneyRoundingUnit());
	}


	public PricingParameters current() {
		return parameters;
	}
}
