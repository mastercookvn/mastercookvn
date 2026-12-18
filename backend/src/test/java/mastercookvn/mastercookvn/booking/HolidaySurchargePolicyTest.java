package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import net.time4j.PlainDate;
import net.time4j.calendar.EastAsianMonth;
import net.time4j.calendar.EastAsianYear;
import net.time4j.calendar.VietnameseCalendar;

class HolidaySurchargePolicyTest {
	private final HolidaySurchargePolicy policy = new HolidaySurchargePolicy();

	@Test
	void fixedSolarDatesDoNotIncludeObservedOrAdjacentDays() {
		for (String date : new String[]{"2027-01-01", "2027-04-30", "2027-05-01", "2027-09-02"}) {
			assertThat(rate(date)).isEqualByComparingTo("0.10");
		}
		for (String date : new String[]{"2027-05-03", "2027-09-03", "2027-02-05", "2027-02-09"}) {
			assertThat(rate(date)).isZero();
		}
	}


	@Test
	void vietnameseLunarDatesMatchIndependentCalendars() {
		for (String date : new String[]{"2025-01-29", "2025-01-30", "2025-01-31", "2027-02-06", "2027-02-07",
				"2027-02-08"}) {
			assertThat(rate(date)).isEqualByComparingTo("0.20");
		}
		assertThat(rate("2025-04-07")).isEqualByComparingTo("0.10");
		assertThat(rate("2027-04-16")).isEqualByComparingTo("0.10");
	}


	@Test
	void configuredRatesAreUsedWithoutStacking() {
		assertThat(policy.rate(LocalDate.of(2027, 2, 6), new BigDecimal("0.70"), new BigDecimal("0.20")))
				.isEqualByComparingTo("0.20");
		assertThat(policy.rate(LocalDate.of(2027, 4, 16), BigDecimal.ZERO, BigDecimal.ONE)).isZero();
	}


	@Test
	void leapLunarMonthDoesNotRepeatTheHoliday() {
		var leapDate = VietnameseCalendar.of(EastAsianYear.forGregorian(2061), EastAsianMonth.valueOf(3).withLeap(), 10)
				.transform(PlainDate.class);
		var solar = LocalDate.of(leapDate.getYear(), leapDate.getMonth(), leapDate.getDayOfMonth());
		assertThat(policy.rate(solar, new BigDecimal("0.10"), new BigDecimal("0.20"))).isZero();
	}


	@Test
	void solarHolidayStillAppliesInLeapLunarMonth() {
		assertThat(rate("2050-04-30")).isEqualByComparingTo("0.10");
	}


	private BigDecimal rate(String date) {
		return policy.rate(LocalDate.parse(date), new BigDecimal("0.10"), new BigDecimal("0.20"));
	}
}
