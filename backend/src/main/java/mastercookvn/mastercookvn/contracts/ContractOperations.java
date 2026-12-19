package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

public interface ContractOperations {
	ContractView preview(UUID orderId, IssueContractInput request);


	ContractView issue(UUID orderId, UUID key, IssueContractInput request);


	PageResponse<ContractSummary> contracts(ContractStatus status, UUID orderId, String q, PageQuery page);


	ContractView contract(UUID id);


	ContractView confirm(UUID id, OnlineConfirmation request);


	ContractView paper(UUID id, PaperConfirmation request);


	AddendumView previewAddendum(UUID id, AddendumInput request);


	AddendumView createAddendum(UUID id, UUID key, AddendumInput request);


	PageResponse<AddendumView> addenda(UUID id, UUID meal, AddendumStatus status, PageQuery page);


	AddendumView addendum(UUID id);


	AddendumView confirmAddendum(UUID id, OnlineConfirmation request);


	AddendumView paperAddendum(UUID id, PaperConfirmation request);


	AddendumView cancelAddendum(UUID id);


	CancellationView requestCancellation(UUID id, UUID key, CancellationInput request);


	PageResponse<CancellationView> cancellations(UUID id, PageQuery page);


	CancellationView confirmCancellation(UUID id, UUID key);


	MealCancellationView noShow(UUID id, UUID key, NoShowInput request);


	SettlementView settlement(UUID id);


	SettlementView close(UUID id, UUID key);
}
