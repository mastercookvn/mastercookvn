package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

/** Contract, addendum, cancellation and settlement use cases behind {@link ContractController}. */
public interface ContractOperations {
	ContractView preview(UUID orderId, IssueContractInput request);


	ContractView issue(UUID orderId, UUID idempotencyKey, IssueContractInput request);


	PageResponse<ContractSummary> contracts(ContractStatus status, UUID orderId, String q, PageQuery page);


	ContractView contract(UUID contractId);


	ContractView confirm(UUID contractId, OnlineConfirmation request);


	ContractView paper(UUID contractId, PaperConfirmation request);


	AddendumView previewAddendum(UUID mealId, AddendumInput request);


	AddendumView createAddendum(UUID mealId, UUID idempotencyKey, AddendumInput request);


	PageResponse<AddendumView> addenda(UUID contractId, UUID mealId, AddendumStatus status, PageQuery page);


	AddendumView addendum(UUID addendumId);


	AddendumView confirmAddendum(UUID addendumId, OnlineConfirmation request);


	AddendumView paperAddendum(UUID addendumId, PaperConfirmation request);


	AddendumView cancelAddendum(UUID addendumId);


	CancellationView requestCancellation(UUID orderId, UUID idempotencyKey, CancellationInput request);


	PageResponse<CancellationView> cancellations(UUID orderId, PageQuery page);


	CancellationView confirmCancellation(UUID requestId, UUID idempotencyKey);


	MealCancellationView noShow(UUID mealId, UUID idempotencyKey, NoShowInput request);


	SettlementView settlement(UUID mealId);


	SettlementView close(UUID mealId, UUID idempotencyKey);
}
