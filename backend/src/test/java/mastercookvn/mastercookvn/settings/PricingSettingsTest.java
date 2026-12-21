package mastercookvn.mastercookvn.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class PricingSettingsTest {
	private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(PricingSettings.class);

	@Test
	void usesConfiguredDefaultsWithoutPersistedSettings() {
		runner.withPropertyValues("app.business-defaults.target-food-cost=0.35",
				"app.business-defaults.money-rounding-unit=500").run(context -> {
					PricingParameters parameters = context.getBean(PricingSettings.class).current();
					assertThat(parameters.targetFoodCost()).isEqualByComparingTo("0.35");
					assertThat(parameters.moneyRoundingUnit()).isEqualByComparingTo("500");
				});
	}


	@Test
	void usesSettingsInEffectNowForEachCalculation() {
		BusinessSettingsRepository repository = mock(BusinessSettingsRepository.class);
		OffsetDateTime now = NOW.atOffset(ZoneOffset.UTC);
		BusinessSettings saved = new BusinessSettings();
		saved.setTargetFoodCost(new BigDecimal("0.40"));
		saved.setMoneyRoundingUnit(new BigDecimal("1000"));
		when(repository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(now))
				.thenReturn(Optional.empty(), Optional.of(saved));
		runner.withPropertyValues("app.business-defaults.target-food-cost=0.35",
				"app.business-defaults.money-rounding-unit=500")
				.withBean(BusinessSettingsRepository.class, () -> repository)
				.withBean(Clock.class, () -> Clock.fixed(NOW, ZoneOffset.UTC)).run(context -> {
					PricingSettings pricing = context.getBean(PricingSettings.class);
					assertThat(pricing.current().targetFoodCost()).isEqualByComparingTo("0.35");
					PricingParameters afterSave = pricing.current();
					assertThat(afterSave.targetFoodCost()).isEqualByComparingTo("0.40");
					assertThat(afterSave.moneyRoundingUnit()).isEqualByComparingTo("1000");
				});
	}


	@Test
	void fallsBackPerValueWhenSettingsLeaveOneEmpty() {
		BusinessSettingsRepository repository = mock(BusinessSettingsRepository.class);
		BusinessSettings saved = new BusinessSettings();
		saved.setTargetFoodCost(new BigDecimal("0.30"));
		when(repository.findFirstByEffectiveAtLessThanEqualOrderByEffectiveAtDescRevisionDesc(
				org.mockito.ArgumentMatchers.any())).thenReturn(Optional.of(saved));
		runner.withPropertyValues("app.business-defaults.target-food-cost=0.35",
				"app.business-defaults.money-rounding-unit=500")
				.withBean(BusinessSettingsRepository.class, () -> repository).run(context -> {
					PricingParameters parameters = context.getBean(PricingSettings.class).current();
					assertThat(parameters.targetFoodCost()).isEqualByComparingTo("0.30");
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
