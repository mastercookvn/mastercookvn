package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;
import mastercookvn.mastercookvn.booking.BookingPricing.ServiceLine;
import org.junit.jupiter.api.Test;

class BookingPricingTest {
	private static final BigDecimal ROUNDING_UNIT = new BigDecimal("500");

	@Test
	void dishAmountIsTheStandardTablePriceTimesServingTables() {
		BigDecimal amount = BookingPricing.dishAmount(
				List.of(new BigDecimal("450000"), new BigDecimal("600000"), new BigDecimal("1400000")), 10);

		assertThat(amount).isEqualByComparingTo("24500000");
	}


	@Test
	void serviceAmountIsRoundedToWholeDongOnlyOnceForTheMeal() {
		BigDecimal amount = BookingPricing.serviceAmount(List.of(new ServiceLine(new BigDecimal("333"), new BigDecimal("1.5")),
				new ServiceLine(new BigDecimal("333"), new BigDecimal("1.5"))));

		assertThat(amount).isEqualByComparingTo("999");
	}


	@Test
	void deliveryIsFreeWithinTheRadiusAndChargedPerKilometreBeyondIt() {
		assertThat(BookingPricing.deliveryFee(new BigDecimal("8"), BigDecimal.TEN, new BigDecimal("15000")))
				.isEqualByComparingTo("0");
		assertThat(BookingPricing.deliveryFee(new BigDecimal("14.5"), BigDecimal.TEN, new BigDecimal("15000")))
				.isEqualByComparingTo("67500");
	}


	@Test
	void taxIsAddedOnAllChargesAndTheTotalIsRoundedToTheUnit() {
		PriceBreakdown price = BookingPricing.price(new MealCharges(new BigDecimal("24500000"),
				new BigDecimal("1500000"), new BigDecimal("67500"), new BigDecimal("200000"), "Tầng 4 không thang máy",
				BigDecimal.ZERO),
				new BigDecimal("0.08"), ROUNDING_UNIT);

		assertThat(price.taxAmount()).isEqualByComparingTo("2101400");
		assertThat(price.total()).isEqualByComparingTo("28369000");
		assertThat(price.roundingDifference()).isEqualByComparingTo("100");
		assertThat(price.dishAmount().add(price.serviceAmount()).add(price.deliveryFee()).add(price.surcharge())
				.add(price.taxAmount()).add(price.roundingDifference())).isEqualByComparingTo(price.total());
	}


	@Test
	void holidaySurchargeIsTaxedAndPartOfTheTotal() {
		PriceBreakdown price = BookingPricing.price(new MealCharges(new BigDecimal("10000000"), BigDecimal.ZERO,
				BigDecimal.ZERO, BigDecimal.ZERO, null, new BigDecimal("1000000")), new BigDecimal("0.1"), ROUNDING_UNIT);

		assertThat(price.holidaySurcharge()).isEqualByComparingTo("1000000");
		assertThat(price.taxAmount()).isEqualByComparingTo("1100000");
		assertThat(price.total()).isEqualByComparingTo("12100000");
	}


	@Test
	void totalsRoundHalfUpAtTwoHundredFiftyDong() {
		assertThat(total("1100250")).isEqualByComparingTo("1100500");
		assertThat(total("1100249")).isEqualByComparingTo("1100000");
	}


	private static BigDecimal total(String untaxed) {
		return BookingPricing.price(new MealCharges(new BigDecimal(untaxed), BigDecimal.ZERO, BigDecimal.ZERO,
				BigDecimal.ZERO, null, BigDecimal.ZERO), BigDecimal.ZERO, ROUNDING_UNIT).total();
	}
}
