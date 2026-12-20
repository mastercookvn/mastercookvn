package mastercookvn.mastercookvn.contracts;

import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.attachments.AttachmentReferences;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.booking.BookingNotFoundException;
import mastercookvn.mastercookvn.booking.Meal;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumContext {
	private final ContractWorkflowRecords records;

	private final BookingAccess access;

	private final EntityManager entities;

	private final BusinessClock clock;

	public AddendumContext(ContractWorkflowRecords records, BookingAccess access, EntityManager entities,
			BusinessClock clock) {
		this.records = records;
		this.access = access;
		this.entities = entities;
		this.clock = clock;
	}


	public Contract meal(UUID meal) {
		access.require(Role.CONSULTANT);
		var value = entities.find(Meal.class, meal);
		if (value == null) {
			throw new BookingNotFoundException();
		}
		var contract = entities.createQuery("select c from Contract c where c.order.id = :order", Contract.class)
				.setParameter("order", value.getOrder().getId()).getResultStream().findFirst()
				.orElseThrow(BookingNotFoundException::new);
		return records.lock(contract.getId());
	}


	public Contract readable(UUID contract) {
		return records.readable(contract);
	}


	public void consultant() {
		access.require(Role.CONSULTANT);
	}


	public void customer(Contract contract) {
		access.require(Role.CUSTOMER);
		if (!access.customer().getId().equals(contract.getOrder().getCustomer().getId())) {
			throw new org.springframework.security.access.AccessDeniedException(
					"Không thể xác nhận phụ lục của khách khác.");
		}
	}


	public UUID actor() {
		return access.actor().getId();
	}


	public OffsetDateTime now() {
		return clock.now();
	}
}
