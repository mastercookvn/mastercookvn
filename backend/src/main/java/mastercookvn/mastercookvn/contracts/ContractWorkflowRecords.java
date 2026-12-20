package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.booking.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractWorkflowRecords {
	private final EntityManager entities;

	private final ResourceHoldExpiry expiry;

	private final ResourceCapacityRecords capacity;

	private final BookingAccess access;

	public ContractWorkflowRecords(EntityManager entities, ResourceHoldExpiry expiry, ResourceCapacityRecords capacity,
			BookingAccess access) {
		this.entities = entities;
		this.expiry = expiry;
		this.capacity = capacity;
		this.access = access;
	}


	public Contract lock(UUID id) {
		expiry.expire();
		var contract = entities.find(Contract.class, id);
		if (contract == null) {
			throw new BookingNotFoundException();
		}
		capacity.lockOrder(contract.getOrder().getId());
		entities.refresh(contract);
		return contract;
	}


	public Contract readable(UUID id) {
		access.require(mastercookvn.mastercookvn.api.ApiTypes.Role.CUSTOMER,
				mastercookvn.mastercookvn.api.ApiTypes.Role.CONSULTANT,
				mastercookvn.mastercookvn.api.ApiTypes.Role.ACCOUNTANT);
		var scope = access.customerScope();
		var contract = lock(id);
		if (scope != null && !scope.equals(contract.getOrder().getCustomer().getId())) {
			throw new BookingNotFoundException();
		}
		return contract;
	}
}
