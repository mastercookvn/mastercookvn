package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.BookingRules;
import org.junit.jupiter.api.Test;

class StaffSuggestionTest {
	@Test
	void suggestsServersPerSetupTablesCooksPerServingTablesAndMoversPerTenSetupTables() {
		Map<StaffPosition, Integer> suggested = StaffSuggestion.suggest(12, 10, BookingRules.defaults());

		assertThat(suggested).containsEntry(StaffPosition.SERVER, 4).containsEntry(StaffPosition.COOK, 3)
				.containsEntry(StaffPosition.DRIVER, 2).containsEntry(StaffPosition.COUNTER, 0);
	}


	@Test
	void aSmallMealStillGetsTheMinimumKitchenCrew() {
		Map<StaffPosition, Integer> suggested = StaffSuggestion.suggest(4, 0, BookingRules.defaults());

		assertThat(suggested).containsEntry(StaffPosition.SERVER, 0).containsEntry(StaffPosition.COOK, 2)
				.containsEntry(StaffPosition.DRIVER, 0);
	}
}
