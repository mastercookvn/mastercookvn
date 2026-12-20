package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WholeDongAllocationTest {
	private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");

	@Test
	void equalRemaindersUseStableUuidOrderAndKeepTheExactTotal() {
		var result = WholeDongAllocation.distribute(new BigDecimal("100001"),
				Map.of(SECOND, new BigDecimal("100000"), FIRST, new BigDecimal("100000")));
		assertThat(result.getFirst().mealId()).isEqualTo(FIRST);
		assertThat(result.getFirst().amount()).isEqualByComparingTo("50001");
		assertThat(result.getLast().amount()).isEqualByComparingTo("50000");
	}


	@Test
	void unequalValuesAreWeightedRatherThanFilledInSequence() {
		var result = WholeDongAllocation.distribute(new BigDecimal("100000"),
				Map.of(FIRST, new BigDecimal("100000"), SECOND, new BigDecimal("300000")));
		assertThat(result.getFirst().amount()).isEqualByComparingTo("25000");
		assertThat(result.getLast().amount()).isEqualByComparingTo("75000");
	}


	@Test
	void zeroObligationsAndAmountsAboveTheRemainingTotalAreRejected() {
		assertThatThrownBy(() -> WholeDongAllocation.distribute(BigDecimal.ONE, Map.of()))
				.isInstanceOf(PaymentValidationException.class);
		assertThatThrownBy(
				() -> WholeDongAllocation.distribute(new BigDecimal("101"), Map.of(FIRST, new BigDecimal("100"))))
				.isInstanceOf(PaymentValidationException.class);
	}
}
