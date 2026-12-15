package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import mastercookvn.mastercookvn.booking.EquipmentDemand.MealSize;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis;
import mastercookvn.mastercookvn.settings.BookingRules;
import org.junit.jupiter.api.Test;

class EquipmentDemandTest {
	private static final BigDecimal DEFAULT_RESERVE = BookingRules.defaults().defaultEquipmentReserveRate();

	@Test
	void perPersonItemsUseTenSeatsPerServingTableAndTheDefaultReserve() {
		EquipmentType plates = type(EquipmentBasis.PERSON, "1", null);

		assertThat(EquipmentDemand.required(plates, new MealSize(22, 20), null, DEFAULT_RESERVE)).isEqualTo(242);
	}


	@Test
	void perTableItemsUseSetupTablesAndAZeroReserveMeansNone() {
		EquipmentType tablecloths = type(EquipmentBasis.SETUP_TABLE, "1", "0");

		assertThat(EquipmentDemand.required(tablecloths, new MealSize(22, 15), null, DEFAULT_RESERVE)).isEqualTo(15);
	}


	@Test
	void perMealItemsRoundUp() {
		EquipmentType stoves = type(EquipmentBasis.MEAL, "2", "0.1");

		assertThat(EquipmentDemand.required(stoves, new MealSize(5, 5), null, DEFAULT_RESERVE)).isEqualTo(3);
	}


	@Test
	void bulkyItemsUseOnlyTheQuantityEnteredByHand() {
		EquipmentType tents = type(EquipmentBasis.MANUAL, null, null);

		assertThat(EquipmentDemand.required(tents, new MealSize(30, 30), 4, DEFAULT_RESERVE)).isEqualTo(4);
		assertThat(EquipmentDemand.required(tents, new MealSize(30, 30), null, DEFAULT_RESERVE)).isZero();
	}


	@Test
	void anItemWithoutARateNeedsNothing() {
		assertThat(EquipmentDemand.required(type(EquipmentBasis.PERSON, null, null), new MealSize(10, 10), null,
				DEFAULT_RESERVE)).isZero();
	}


	private static EquipmentType type(EquipmentBasis basis, String rate, String reserve) {
		EquipmentType type = new EquipmentType();
		type.setBasis(basis);
		type.setRate(rate == null ? null : new BigDecimal(rate));
		type.setReserve(reserve == null ? null : new BigDecimal(reserve));
		return type;
	}
}
