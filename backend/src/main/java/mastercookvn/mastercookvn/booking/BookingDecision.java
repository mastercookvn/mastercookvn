package mastercookvn.mastercookvn.booking;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.contracts.ContractIssuance;
import mastercookvn.mastercookvn.contracts.ContractDtos.IssueContractInput;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class BookingDecision {
	private final ContractIssuance issuance;

	private final ResourceCapacityRecords records;

	private final BookingAccess access;

	private final BusinessClock clock;

	public BookingDecision(ContractIssuance issuance, ResourceCapacityRecords records, BookingAccess access,
			BusinessClock clock) {
		this.issuance = issuance;
		this.records = records;
		this.access = access;
		this.clock = clock;
	}


	public void accept(UUID order, UUID key, IssueContractInput input) {
		issuance.acceptAndIssue(order, key, input);
	}


	public void requireConsultant() {
		access.require(Role.CONSULTANT);
	}


	public void reject(UUID order, BookingDtos.RejectOrder input) {
		access.require(Role.CONSULTANT);
		if (input == null || input.reason() == null || input.reason().isBlank()) {
			throw new InvalidBookingException("Cần nhập lý do từ chối.");
		}
		records.reject(order, input.reason().strip(), access.actor(), clock.now());
	}
}
