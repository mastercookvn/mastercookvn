package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Comparator;
import java.util.UUID;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsView;
import org.springframework.stereotype.Component;

@Component
public class CancellationPolicy {
	public ContractDtos.MealCancellationView calculate(UUID meal, CancellationFacts facts,
			BusinessSettingsView settings) {
		var duration = Duration.between(facts.requestedAt(), facts.startsAt());
		var basis = facts.requiredDeposit().min(facts.remainingAllocatedPaid()).max(BigDecimal.ZERO);
		var excess = facts.remainingAllocatedPaid().subtract(basis).max(BigDecimal.ZERO);
		var rate = facts.noShow()
				? BigDecimal.ZERO
				: settings.values().depositRefundTiers().stream()
						.filter(tier -> duration.compareTo(Duration.ofDays(tier.minimumDays())) >= 0)
						.max(Comparator.comparingInt(tier -> tier.minimumDays())).map(tier -> tier.refundRate())
						.orElse(BigDecimal.ZERO);
		var refundedDeposit = basis.multiply(rate).setScale(0, RoundingMode.HALF_UP);
		return ContractDtos.MealCancellationView.builder().mealId(meal)
				.hoursRemaining(BigDecimal.valueOf(duration.toSeconds()).divide(new BigDecimal("3600"), 6,
						RoundingMode.HALF_UP))
				.refundBasisDeposit(basis).excessPrepayment(excess).refundRate(rate).processingFee(BigDecimal.ZERO)
				.refundAmount(excess.add(refundedDeposit)).retainedAmount(basis.subtract(refundedDeposit))
				.agreedAdditionalCharge(facts.agreedAdditionalCharge()).agreementNotes(facts.agreementNotes()).build();
	}
}
