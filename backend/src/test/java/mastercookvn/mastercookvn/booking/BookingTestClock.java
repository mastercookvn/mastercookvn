package mastercookvn.mastercookvn.booking;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
class BookingTestClock {
	@Bean
	@Primary
	Clock bookingClock() {
		return Clock.fixed(Instant.parse("2027-01-01T18:00:00Z"), ZoneOffset.UTC);
	}
}
