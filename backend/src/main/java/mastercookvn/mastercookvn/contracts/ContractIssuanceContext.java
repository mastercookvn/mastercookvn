package mastercookvn.mastercookvn.contracts;

import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractIssuanceContext {
	private final BookingAccess access;

	private final BusinessClock clock;

	private final ResourceHoldExpiry expiry;

	private final ResourceAvailability resources;

	public ContractIssuanceContext(BookingAccess access, BusinessClock clock, ResourceHoldExpiry expiry,
			ResourceAvailability resources) {
		this.access = access;
		this.clock = clock;
		this.expiry = expiry;
		this.resources = resources;
	}


	public void requireConsultant() {
		access.require(Role.CONSULTANT);
	}


	public UUID actor() {
		return access.actor().getId();
	}


	public OffsetDateTime now() {
		return clock.now();
	}


	public void expire() {
		expiry.expire();
	}


	public void reserve(UUID order, ContractDtos.ContractView contract) {
		resources.reserve(order, contract.id(), contract.depositDeadline());
	}


	public void requireCapacity(UUID order) {
		if (!resources.check(order).sufficient()) {
			throw new BookingConflictException("Không đủ dụng cụ hoặc nhân sự để nhận toàn bộ đơn.");
		}
	}
}
