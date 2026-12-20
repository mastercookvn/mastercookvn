package mastercookvn.mastercookvn.staffing;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.stereotype.Component;

@Component
public class StaffShiftPolicy {
	public void validate(Shift proposed, List<Shift> existing, BusinessSettingsInput policy) {
		if (!proposed.endsAt().isAfter(proposed.startsAt())) {
			throw new BookingConflictException("Giờ kết thúc phải sau giờ bắt đầu.");
		}
		for (var other : existing) {
			requireRest(proposed, other, policy.minimumRestHoursBetweenShifts());
		}
		var daily = new HashMap<LocalDate, Duration>();
		for (var shift : existing) {
			accumulate(daily, shift);
		}
		accumulate(daily, proposed);
		var limit = Duration.ofHours(policy.maximumWorkingHoursPerDay());
		if (daily.values().stream().anyMatch(duration -> duration.compareTo(limit) > 0)) {
			throw new BookingConflictException("Tổng giờ làm trong ngày vượt giới hạn.");
		}
	}


	private static void requireRest(Shift proposed, Shift other, int minimumHours) {
		Duration gap;
		if (!proposed.startsAt().isBefore(other.endsAt())) {
			gap = Duration.between(other.endsAt(), proposed.startsAt());
		} else if (!other.startsAt().isBefore(proposed.endsAt())) {
			gap = Duration.between(proposed.endsAt(), other.startsAt());
		} else {
			throw new BookingConflictException("Nhân viên đã được phân công trong khung giờ này.");
		}
		if (gap.compareTo(Duration.ofHours(minimumHours)) < 0) {
			throw new BookingConflictException("Khoảng nghỉ giữa hai ca chưa đủ.");
		}
	}


	private static void accumulate(HashMap<LocalDate, Duration> daily, Shift shift) {
		var cursor = shift.startsAt().atZoneSameInstant(BusinessClock.ZONE);
		var end = shift.endsAt().atZoneSameInstant(BusinessClock.ZONE);
		while (cursor.isBefore(end)) {
			var midnight = cursor.toLocalDate().plusDays(1).atStartOfDay(BusinessClock.ZONE);
			var until = midnight.isBefore(end) ? midnight : end;
			daily.merge(cursor.toLocalDate(), Duration.between(cursor, until), Duration::plus);
			cursor = until;
		}
	}

	public record Shift(OffsetDateTime startsAt, OffsetDateTime endsAt) {
	}
}
