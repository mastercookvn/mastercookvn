package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationContext {
	private final BookingAccess access;

	private final ResourceHoldExpiry expiry;

	private final ResourceCapacityRecords capacity;

	private final EntityManager entities;

	public CancellationContext(BookingAccess access, ResourceHoldExpiry expiry, ResourceCapacityRecords capacity,
			EntityManager entities) {
		this.access = access;
		this.expiry = expiry;
		this.capacity = capacity;
		this.entities = entities;
	}


	public Order order(UUID id, boolean readOnly) {
		if (readOnly) {
			access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		} else {
			access.require(Role.CUSTOMER, Role.CONSULTANT);
		}
		expiry.expire();
		capacity.lockOrder(id);
		var order = entities.find(Order.class, id);
		entities.refresh(order);
		var scope = readOnly ? access.customerScope() : writableCustomer();
		if (scope != null && !scope.equals(order.getCustomer().getId())) {
			throw new BookingNotFoundException();
		}
		return order;
	}


	private UUID writableCustomer() {
		return ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.CONSULTANT})
				? null
				: access.customer().getId();
	}


	public Order noShow(UUID meal) {
		access.require(Role.CONSULTANT);
		var value = entities.find(Meal.class, meal);
		if (value == null) {
			throw new BookingNotFoundException();
		}
		return order(value.getOrder().getId(), false);
	}


	public Account actor() {
		return access.actor();
	}
}
