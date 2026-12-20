package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.booking.BookingNotFoundException;
import mastercookvn.mastercookvn.booking.Meal;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class SettlementContext {
	private final EntityManager entities;

	private final ContractWorkflowRecords contracts;

	private final BookingAccess access;

	public SettlementContext(EntityManager entities, ContractWorkflowRecords contracts, BookingAccess access) {
		this.entities = entities;
		this.contracts = contracts;
		this.access = access;
	}


	public UUID readable(UUID mealId) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		var meal = entities.find(Meal.class, mealId);
		if (meal == null) {
			throw new BookingNotFoundException();
		}
		var contract = entities.createQuery("select c.id from Contract c where c.order.id = :id", UUID.class)
				.setParameter("id", meal.getOrder().getId()).getResultStream().findFirst()
				.orElseThrow(BookingNotFoundException::new);
		contracts.readable(contract);
		return contract;
	}


	public void accountant() {
		access.require(Role.ACCOUNTANT);
	}
}
