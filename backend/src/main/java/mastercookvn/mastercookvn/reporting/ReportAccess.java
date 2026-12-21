package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.booking.ResourceHoldExpiry;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ReportAccess {
	private final BookingAccess access;

	private final ResourceHoldExpiry expiry;

	public ReportAccess(BookingAccess access, ResourceHoldExpiry expiry) {
		this.access = access;
		this.expiry = expiry;
	}


	public Range dates(LocalDate from, LocalDate to) {
		if (from == null || to == null || from.isAfter(to)) {
			throw invalid();
		}
		return new Range(BusinessClock.startOf(from), BusinessClock.startOf(to.plusDays(1)));
	}


	public YearMonth month(String value) {
		try {
			if (value == null) {
				throw invalid();
			}
			return YearMonth.parse(value);
		} catch (DateTimeParseException failure) {
			throw invalid();
		}
	}


	public void require(Role... roles) {
		access.require(roles);
	}


	public void expire() {
		expiry.expire();
	}


	public static ApplicationException invalid() {
		return new ApplicationException(ApplicationException.Kind.INVALID_INPUT, "INVALID_REPORT_FILTER",
				"Khoảng thời gian hoặc bộ lọc báo cáo không hợp lệ.");
	}

	public record Range(OffsetDateTime from, OffsetDateTime to) {
	}
}
