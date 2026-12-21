package mastercookvn.mastercookvn.reporting;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ReviewContext {
	private final BookingAccess access;

	private final EntityManager entities;

	private final ResourceHoldExpiry expiry;

	private final ResourceCapacityRecords capacity;

	public ReviewContext(BookingAccess access, EntityManager entities, ResourceHoldExpiry expiry,
			ResourceCapacityRecords capacity) {
		this.access = access;
		this.entities = entities;
		this.expiry = expiry;
		this.capacity = capacity;
	}


	public Meal meal(UUID id, boolean write) {
		if (write) {
			access.require(Role.CUSTOMER, Role.CONSULTANT);
		} else {
			access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		}
		expiry.expire();
		var meal = entities.find(Meal.class, id);
		if (meal == null) {
			throw missing();
		}
		capacity.lockOrder(meal.getOrder().getId());
		entities.refresh(meal);
		UUID owner = write ? writableCustomer() : access.customerScope();
		if (owner != null && !owner.equals(meal.getOrder().getCustomer().getId())) {
			throw missing();
		}
		return meal;
	}


	public UUID actor() {
		return access.actor().getId();
	}


	public void accountant() {
		access.require(Role.ACCOUNTANT);
	}


	private UUID writableCustomer() {
		return ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.CONSULTANT})
				? null
				: access.customer().getId();
	}


	static ApplicationException missing() {
		return new ApplicationException(Kind.NOT_FOUND, "REVIEW_NOT_FOUND", "Không tìm thấy đánh giá của bữa.");
	}
}
