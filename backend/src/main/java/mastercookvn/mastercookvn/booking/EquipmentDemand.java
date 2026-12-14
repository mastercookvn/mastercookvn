package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.settings.BookingRules;

/**
 * Equipment needed by one meal (UC-DT-04): ceil(rate × basis × (1 + reserve)). Per-person items use serving tables ×
 * 10 standard seats; per-table items use setup tables; bulky items counted per meal use the quantity entered by hand.
 * An empty reserve uses the default (TS04).
 */
final class EquipmentDemand {
	private EquipmentDemand() {
	}


	static int required(EquipmentType type, MealSize size, Integer manualQuantity, BigDecimal defaultReserveRate) {
		BigDecimal basis = switch (type.getBasis()) {
			case PERSON -> BigDecimal.valueOf((long) size.servingTables() * BookingRules.SEATS_PER_TABLE);
			case SETUP_TABLE -> BigDecimal.valueOf(size.setupTables());
			case MEAL -> BigDecimal.ONE;
			case MANUAL -> null;
		};
		if (basis == null) {
			return manualQuantity == null ? 0 : manualQuantity;
		}
		if (type.getRate() == null) {
			return 0;
		}
		BigDecimal reserve = type.getReserve() == null ? defaultReserveRate : type.getReserve();
		return type.getRate().multiply(basis).multiply(BigDecimal.ONE.add(reserve)).setScale(0, RoundingMode.CEILING)
				.intValueExact();
	}


	record MealSize(int servingTables, int setupTables) {
	}
}
