package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.booking.ResourceCapacityRecords;
import mastercookvn.mastercookvn.booking.ResourceHoldExpiry;
import mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class MealProgressCommands {
	private final BookingAccess access;

	private final ResourceHoldExpiry expiry;

	private final ResourceCapacityRecords capacity;

	private final MealProgressRecords records;

	public MealProgressCommands(BookingAccess access, ResourceHoldExpiry expiry, ResourceCapacityRecords capacity,
			MealProgressRecords records) {
		this.access = access;
		this.expiry = expiry;
		this.capacity = capacity;
		this.records = records;
	}


	public MealProgressView advance(UUID meal, UUID key, ProgressInput input) {
		access.require(Role.CONSULTANT, Role.STOREKEEPER);
		if (key == null || input == null || input.action() == null) {
			throw new BookingConflictException("Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		expiry.expire();
		var order = records.order(meal);
		capacity.lockOrder(order);
		return records.advance(new MealProgressRecords.Command(access.actor().getId(), key, meal, input.action()));
	}
}
