package mastercookvn.mastercookvn.equipment;

import java.math.BigDecimal;
import mastercookvn.mastercookvn.equipment.EquipmentDtos.CountLineInput;

final class CompensationPolicy {
	private CompensationPolicy() {
	}


	static int customerLiableQuantity(int issued, CountLineInput count, BigDecimal exemptLossRate) {
		long damagedOrLost = (long) count.damaged() + count.lost();
		if ((long) count.returnedGood() + damagedOrLost != issued || count.customerLiableQuantity() > damagedOrLost) {
			throw new CountMismatchException();
		}
		boolean withinExemption = BigDecimal.valueOf(damagedOrLost)
				.compareTo(exemptLossRate.multiply(BigDecimal.valueOf(issued))) <= 0;
		return withinExemption ? 0 : count.customerLiableQuantity();
	}
}
