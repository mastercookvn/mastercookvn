package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Pricing parameters for new calculations: the business settings in effect now,
 * falling back to the configured defaults when no settings row is in effect yet
 * (or a value is missing).
 */
@Component
@EnableConfigurationProperties(BusinessDefaults.class)
public class PricingSettings {
	private final BusinessDefaults defaults;

	private final ObjectProvider<BusinessSettingsRepository> settings;

	private final ObjectProvider<Clock> clock;

	// Providers: the DB-free api-review profile has no repository, and only the api
	// profile defines a Clock.
	public PricingSettings(BusinessDefaults defaults, ObjectProvider<BusinessSettingsRepository> settings,
			ObjectProvider<Clock> clock) {
		this.defaults = defaults;
		this.settings = settings;
		this.clock = clock;
		// Fail at startup, not at the first catalog request, when the defaults are
		// invalid.
		fromDefaults();
	}


	public PricingParameters current() {
		return effectiveSettings().map(this::fromSettings).orElseGet(this::fromDefaults);
	}


	private Optional<BusinessSettings> effectiveSettings() {
		BusinessSettingsRepository repository = settings.getIfAvailable();
		if (repository == null) {
			return Optional.empty();
		}
		OffsetDateTime now = OffsetDateTime.now(clock.getIfAvailable(Clock::systemUTC));
		return repository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(now);
	}


	private PricingParameters fromSettings(BusinessSettings current) {
		return new PricingParameters(orDefault(current.getTargetFoodCost(), defaults.targetFoodCost()),
				orDefault(current.getMoneyRoundingUnit(), defaults.moneyRoundingUnit()));
	}


	private PricingParameters fromDefaults() {
		return new PricingParameters(defaults.targetFoodCost(), defaults.moneyRoundingUnit());
	}


	private static BigDecimal orDefault(BigDecimal value, BigDecimal fallback) {
		return value == null ? fallback : value;
	}
}
