package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.AddendumStatus;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class AddendumApplication {
	private final AddendumStore store;

	private final AddendumChanges changes;

	private final AddendumCapacity capacity;

	private final AddendumFunding funding;

	public AddendumApplication(AddendumStore store, AddendumChanges changes, AddendumCapacity capacity,
			AddendumFunding funding) {
		this.store = store;
		this.changes = changes;
		this.capacity = capacity;
		this.funding = funding;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void applyFunded(UUID contractId) {
		var contract = changes.lock(contractId);
		for (var id : funding.pending(contractId)) {
			applyOne(contract, id);
		}
	}


	private void applyOne(Contract contract, UUID id) {
		var value = store.read(id);
		if (value.confirmation() == null) {
			return;
		}
		var meal = changes.meal(value.mealId());
		if (contract.getStatus() != ContractStatus.ACTIVE || meal.getStatus() != MealStatus.CONFIRMED) {
			funding.blocked(id, "Bữa không còn được áp dụng phụ lục.");
			return;
		}
		String deadline = funding.deadlineIssue(contract, meal, value);
		if (deadline != null) {
			funding.blocked(id, deadline);
			return;
		}
		if (!funding.sufficient(value)) {
			funding.awaiting(id);
			return;
		}
		if (!store.unchanged(value.before(), changes.current(meal))) {
			funding.blocked(id, "Bữa đã thay đổi so với nội dung phụ lục.");
			return;
		}
		if (!capacity.available(contract, value.mealId(), value.after())) {
			funding.blocked(id, "Không đủ tài nguyên để áp dụng phụ lục.");
			return;
		}
		changes.apply(contract, value);
		capacity.replace(contract, value.mealId());
		funding.applied(id);
	}


	public void requireCapacity(UUID id) {
		var value = store.read(id);
		var contract = changes.lock(value.contractId());
		if (value.status() == AddendumStatus.APPLIED) {
			return;
		}
		var meal = changes.meal(value.mealId());
		requireCurrent(contract, meal, value);
		String deadline = funding.deadlineIssue(contract, meal, value);
		if (deadline != null) {
			throw new BookingConflictException(deadline);
		}
		if (funding.sufficient(value)) {
			capacity.check(contract, value.mealId(), value.after());
		}
	}


	private void requireCurrent(Contract contract, mastercookvn.mastercookvn.booking.Meal meal,
			ContractDtos.AddendumView value) {
		if (contract.getStatus() != ContractStatus.ACTIVE || meal.getStatus() != MealStatus.CONFIRMED
				|| !store.unchanged(value.before(), changes.current(meal))) {
			throw new BookingConflictException("Bữa đã thay đổi hoặc không còn được áp dụng phụ lục.");
		}
	}
}
