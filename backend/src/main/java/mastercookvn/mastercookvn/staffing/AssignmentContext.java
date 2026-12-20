package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.settings.SettingsService;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AssignmentContext {
	private final BookingAccess access;

	private final ResourceHoldExpiry expiry;

	private final ResourceCapacityRecords capacity;

	private final SettingsService settings;

	public AssignmentContext(BookingAccess access, ResourceHoldExpiry expiry, ResourceCapacityRecords capacity,
			SettingsService settings) {
		this.access = access;
		this.expiry = expiry;
		this.capacity = capacity;
		this.settings = settings;
	}


	public void authorize() {
		access.require(Role.HR_MANAGER);
	}


	public void lock() {
		authorize();
		expiry.expire();
	}


	public void requireMeal(Meal meal) {
		capacity.lockOrder(meal.getOrder().getId());
		if (meal.getStatus() != MealStatus.CONFIRMED) {
			throw new BookingConflictException("Chỉ phân công cho bữa đã xác nhận.");
		}
	}


	public Account actor() {
		return access.actor();
	}


	public BusinessSettingsInput policy() {
		return settings.currentSnapshot().values();
	}
}
