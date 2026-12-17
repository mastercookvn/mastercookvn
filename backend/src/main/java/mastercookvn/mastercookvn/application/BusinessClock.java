package mastercookvn.mastercookvn.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Current time and the business calendar (dates and months in Vietnam time).
 * Uses the application {@link Clock} when one is defined, otherwise the system
 * clock.
 */
@Component
public class BusinessClock {
	public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	private final Clock clock;

	@Autowired
	public BusinessClock(ObjectProvider<Clock> clock) {
		this(clock.getIfAvailable(Clock::systemUTC));
	}


	public BusinessClock(Clock clock) {
		this.clock = clock.withZone(ZONE);
	}


	public OffsetDateTime now() {
		return OffsetDateTime.now(clock);
	}


	public YearMonth currentMonth() {
		return YearMonth.now(clock);
	}


	public static YearMonth monthOf(OffsetDateTime instant) {
		return YearMonth.from(instant.atZoneSameInstant(ZONE));
	}


	public static OffsetDateTime startOf(YearMonth month) {
		return startOf(month.atDay(1));
	}


	public static OffsetDateTime startOf(LocalDate date) {
		return date.atStartOfDay(ZONE).toOffsetDateTime();
	}
}
