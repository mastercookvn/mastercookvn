package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.CONSULTANT;

import java.util.HashSet;
import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class MealPreparation {
	private final BookingAccess access;

	private final MealPreparationRecords records;

	private final SettingsService settings;

	private final Validator validator;

	public MealPreparation(BookingAccess access, MealPreparationRecords records, SettingsService settings,
			Validator validator) {
		this.access = access;
		this.records = records;
		this.settings = settings;
		this.validator = validator;
	}


	public SurveyView survey(UUID mealId, SurveyInput request) {
		access.require(CONSULTANT);
		validate(request);
		var positions = new HashSet<Integer>();
		if (request.answers().stream().anyMatch(a -> !positions.add(a.sortOrder()))) {
			throw new InvalidBookingException("Thứ tự câu trả lời khảo sát không được trùng.");
		}
		if (request.agreedSurcharge().signum() > 0
				&& (request.surchargeReason() == null || request.surchargeReason().isBlank())) {
			throw new InvalidBookingException("Phụ thu thỏa thuận phải có lý do.");
		}
		return records.survey(records.lock(mealId), request, settings.currentSnapshot(), access.actor());
	}


	public void resourcePlan(UUID mealId, ResourcePlanInput request) {
		access.require(CONSULTANT);
		validate(request);
		var ids = new HashSet<UUID>();
		if (request.manualEquipment().stream().anyMatch(line -> !ids.add(line.equipmentTypeId()))) {
			throw new InvalidBookingException("Loại dụng cụ nhập tay không được trùng.");
		}
		var meal = records.lock(mealId);
		var policy = settings.currentSnapshot().values();
		if (request.equipmentStartsAt().isAfter(meal.getStartsAt()) || request.equipmentEndsAt()
				.isBefore(meal.getEndsAt().plusHours(policy.equipmentCleaningBufferHours()))) {
			throw new InvalidBookingException("Khung dụng cụ phải bao phủ bữa và đủ thời gian vệ sinh sau thu hồi.");
		}
		records.resourcePlan(meal, request, access.actor());
	}


	private void validate(Object request) {
		if (request == null || !validator.validate(request).isEmpty()) {
			throw new InvalidBookingException("Thông tin khảo sát hoặc kế hoạch tài nguyên không hợp lệ.");
		}
	}
}
