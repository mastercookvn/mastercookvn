package mastercookvn.mastercookvn.payments;

import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.ContractWorkflowRecords;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class OnlineRequestContext {
	private final ContractWorkflowRecords records;

	private final BookingAccess access;

	private final BusinessClock clock;

	public OnlineRequestContext(ContractWorkflowRecords records, BookingAccess access, BusinessClock clock) {
		this.records = records;
		this.access = access;
		this.clock = clock;
	}


	public Contract customerContract(UUID id) {
		access.require(Role.CUSTOMER);
		var contract = records.lock(id);
		var customer = access.actor().getCustomer();
		if (customer == null || !customer.getId().equals(contract.getOrder().getCustomer().getId())) {
			throw new AccessDeniedException("Chỉ khách hàng của hợp đồng được tạo yêu cầu thanh toán.");
		}
		return contract;
	}


	public void readable(UUID contract) {
		access.require(Role.CUSTOMER, Role.ACCOUNTANT);
		records.readable(contract);
	}


	public UUID actor() {
		return access.actor().getId();
	}


	public OffsetDateTime now() {
		return clock.now();
	}
}
