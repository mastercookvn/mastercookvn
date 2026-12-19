package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class ResourceAvailability {
	private final ResourceHoldExpiry expiry;

	private final ResourceCapacityRecords records;

	private final ResourceCapacityEvaluation evaluation;

	private final BookingAccess access;

	public ResourceAvailability(ResourceHoldExpiry expiry, ResourceCapacityRecords records,
			ResourceCapacityEvaluation evaluation, BookingAccess access) {
		this.expiry = expiry;
		this.records = records;
		this.evaluation = evaluation;
		this.access = access;
	}


	@Transactional
	public BookingDtos.AvailabilityView check(UUID orderId) {
		access.require(Role.CONSULTANT);
		expiry.expire();
		return evaluation.evaluate(orderId, records.lockOrder(orderId));
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void reserve(UUID orderId, UUID contractId, OffsetDateTime expiresAt) {
		expiry.expire();
		var meals = records.lockOrder(orderId);
		records.requireReservable(orderId, contractId, expiresAt);
		var result = evaluation.evaluate(orderId, meals);
		if (!result.sufficient()) {
			throw new BookingConflictException("Không đủ dụng cụ hoặc nhân sự để giữ toàn bộ đơn.");
		}
		for (Meal meal : meals) {
			var view = result.meals().stream().filter(item -> item.mealId().equals(meal.getId())).findFirst()
					.orElseThrow();
			records.reserveEquipment(meal, view.equipment(), expiresAt);
			records.reserveStaff(meal, contractId, view, expiresAt);
		}
	}
}
