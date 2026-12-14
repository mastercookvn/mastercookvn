package mastercookvn.mastercookvn.booking;

import java.util.EnumMap;
import java.util.Map;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.BookingRules;

/**
 * Suggested headcount for a meal: servers ceil(setup tables / 3) (TS22), cooks max(2, ceil(serving tables / 5))
 * (TS23), movers 2 per 10 setup tables (TS24). Counter staff have no suggestion.
 */
final class StaffSuggestion {
	private StaffSuggestion() {
	}


	static Map<StaffPosition, Integer> suggest(int servingTables, int setupTables, BookingRules rules) {
		Map<StaffPosition, Integer> suggested = new EnumMap<>(StaffPosition.class);
		suggested.put(StaffPosition.SERVER, ceilDivide(setupTables, rules.setupTablesPerServer()));
		suggested.put(StaffPosition.COOK,
				Math.max(rules.minimumCooks(), ceilDivide(servingTables, rules.servingTablesPerCook())));
		suggested.put(StaffPosition.DRIVER, ceilDivide(setupTables * rules.driversPerTenTables(), 10));
		suggested.put(StaffPosition.COUNTER, 0);
		return suggested;
	}


	private static int ceilDivide(int dividend, int divisor) {
		return divisor <= 0 ? 0 : Math.ceilDiv(dividend, divisor);
	}
}
