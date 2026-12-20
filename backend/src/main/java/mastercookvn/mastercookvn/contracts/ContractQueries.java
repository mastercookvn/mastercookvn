package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.util.UUID;
import mastercookvn.mastercookvn.booking.BookingAccess;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractQueries {
	private final ContractWorkflowRecords records;

	private final ContractBalances balances;

	private final ContractQueryPages pages;

	private final BookingAccess access;

	public ContractQueries(ContractWorkflowRecords records, ContractBalances balances, ContractQueryPages pages,
			BookingAccess access) {
		this.records = records;
		this.balances = balances;
		this.pages = pages;
		this.access = access;
	}


	public ContractView contract(UUID id) {
		return balances.view(records.readable(id));
	}


	public PageResponse<ContractSummary> contracts(ContractStatus status, UUID orderId, String q, PageQuery page) {
		access.require(Role.CUSTOMER, Role.CONSULTANT, Role.ACCOUNTANT);
		var scope = access.customerScope();
		return pages.search(new ContractQueryPages.Filter(status, orderId, scope == null ? q : null, scope), page);
	}
}
