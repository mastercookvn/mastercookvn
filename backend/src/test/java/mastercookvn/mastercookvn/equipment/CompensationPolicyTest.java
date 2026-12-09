package mastercookvn.mastercookvn.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import mastercookvn.mastercookvn.equipment.EquipmentDtos.CountLineInput;
import org.junit.jupiter.api.Test;

class CompensationPolicyTest {
	private static final BigDecimal ONE_PERCENT = new BigDecimal("0.01");

	@Test
	void waivesLiabilityWhenDamagedAndLostStayWithinThreshold() {
		assertThat(CompensationPolicy.customerLiableQuantity(100, new CountLineInput(null, 99, 1, 0, 1, null),
				ONE_PERCENT)).isZero();
	}


	@Test
	void keepsRequestedLiabilityOnceThresholdIsExceeded() {
		assertThat(CompensationPolicy.customerLiableQuantity(100, new CountLineInput(null, 98, 1, 1, 2, null),
				ONE_PERCENT)).isEqualTo(2);
		assertThat(CompensationPolicy.customerLiableQuantity(100, new CountLineInput(null, 98, 1, 1, 1, null),
				ONE_PERCENT)).isEqualTo(1);
	}


	@Test
	void allowsNoLiabilityWhenCustomerIsNotCharged() {
		assertThat(
				CompensationPolicy.customerLiableQuantity(10, new CountLineInput(null, 5, 3, 2, 0, null), ONE_PERCENT))
				.isZero();
	}


	@Test
	void rejectsUnbalancedTotals() {
		assertThatThrownBy(() -> CompensationPolicy.customerLiableQuantity(10,
				new CountLineInput(null, 5, 3, 1, 0, null), ONE_PERCENT)).isInstanceOf(CountMismatchException.class);
	}


	@Test
	void rejectsLiabilityAboveDamagedAndLost() {
		assertThatThrownBy(() -> CompensationPolicy.customerLiableQuantity(10,
				new CountLineInput(null, 5, 3, 2, 6, null), ONE_PERCENT)).isInstanceOf(CountMismatchException.class);
	}
}
