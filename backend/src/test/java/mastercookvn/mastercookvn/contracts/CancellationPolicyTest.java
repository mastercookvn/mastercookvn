package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.settings.SettingsDtos.*;
import org.junit.jupiter.api.Test;

class CancellationPolicyTest {
	private final OffsetDateTime now = OffsetDateTime.parse("2027-01-01T18:00:00Z");

	@Test
	void refundTiersUseExactRequestInstantsAndReturnAllExcess() {
		assertThat(calculate(now.plusDays(30), "2000000", "3000000", false).refundAmount())
				.isEqualByComparingTo("3000000");
		assertThat(calculate(now.plusDays(30).minusNanos(1), "2000000", "3000000", false).refundAmount())
				.isEqualByComparingTo("2000000");
		assertThat(calculate(now.plusDays(15), "2000000", "3000000", false).refundAmount())
				.isEqualByComparingTo("2000000");
		assertThat(calculate(now.plusDays(15).minusNanos(1), "2000000", "3000000", false).refundAmount())
				.isEqualByComparingTo("1000000");
	}


	@Test
	void basisNeverExceedsRemainingPaidAndNoShowDoesNotDuplicateFoodCharge() {
		var partial = calculate(now.plusDays(20), "2000000", "1000000", false);
		assertThat(partial.refundBasisDeposit()).isEqualByComparingTo("1000000");
		assertThat(partial.refundAmount()).isEqualByComparingTo("500000");
		assertThat(partial.processingFee()).isZero();
		var absent = calculate(now, "2000000", "2500000", true);
		assertThat(absent.refundAmount()).isEqualByComparingTo("500000");
		assertThat(absent.retainedAmount()).isEqualByComparingTo("2000000");
	}


	private ContractDtos.MealCancellationView calculate(OffsetDateTime start, String required, String paid,
			boolean absent) {
		var values = mock(BusinessSettingsInput.class);
		when(values.depositRefundTiers()).thenReturn(List.of(new RefundTier(30, BigDecimal.ONE),
				new RefundTier(15, new BigDecimal(".5")), new RefundTier(0, BigDecimal.ZERO)));
		return new CancellationPolicy().calculate(UUID.randomUUID(),
				CancellationFacts.builder().requestedAt(now).startsAt(start).requiredDeposit(new BigDecimal(required))
						.remainingAllocatedPaid(new BigDecimal(paid)).noShow(absent)
						.agreedAdditionalCharge(BigDecimal.ZERO).build(),
				new BusinessSettingsView(values, now, null));
	}
}
