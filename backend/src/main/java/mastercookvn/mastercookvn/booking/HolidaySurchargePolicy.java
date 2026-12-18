package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;
import net.time4j.PlainDate;
import net.time4j.calendar.VietnameseCalendar;
import org.springframework.stereotype.Component;

@Component
public class HolidaySurchargePolicy {
	private static final Set<MonthDay> SOLAR_HOLIDAYS = Set.of(MonthDay.of(1, 1), MonthDay.of(4, 30), MonthDay.of(5, 1),
			MonthDay.of(9, 2));

	public BigDecimal rate(LocalDate serviceDate, BigDecimal holidayRate, BigDecimal tetRate) {
		BigDecimal solarRate = SOLAR_HOLIDAYS.contains(MonthDay.from(serviceDate)) ? holidayRate : BigDecimal.ZERO;
		var lunar = PlainDate.of(serviceDate.getYear(), serviceDate.getMonthValue(), serviceDate.getDayOfMonth())
				.transform(VietnameseCalendar.class);
		return solarRate.max(lunarRate(lunar, holidayRate, tetRate));
	}


	private static BigDecimal lunarRate(VietnameseCalendar lunar, BigDecimal holidayRate, BigDecimal tetRate) {
		if (lunar.getMonth().isLeap()) {
			return BigDecimal.ZERO;
		}
		int month = lunar.getMonth().getNumber();
		if (month == 1 && lunar.getDayOfMonth() <= 3) {
			return tetRate;
		}
		return month == 3 && lunar.getDayOfMonth() == 10 ? holidayRate : BigDecimal.ZERO;
	}
}
