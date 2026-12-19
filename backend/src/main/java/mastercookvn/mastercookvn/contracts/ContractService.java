package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

@Service
@org.springframework.context.annotation.Lazy
@org.springframework.context.annotation.Profile("!api-review")
public class ContractService implements ContractOperations {
	private final ContractIssuance issuance;

	public ContractService(@org.springframework.context.annotation.Lazy ContractIssuance issuance) {
		this.issuance = issuance;
	}


	public ContractView preview(UUID orderId, IssueContractInput request) {
		return issuance.preview(orderId, request);
	}


	public ContractView issue(UUID orderId, UUID idempotencyKey, IssueContractInput request) {
		return issuance.acceptAndIssue(orderId, idempotencyKey, request);
	}


	public PageResponse<ContractSummary> contracts(ContractStatus status, UUID orderId, String q, PageQuery page) {
		throw new NotImplementedException();
	}


	public ContractView contract(UUID contractId) {
		throw new NotImplementedException();
	}


	public ContractView confirm(UUID contractId, OnlineConfirmation request) {
		throw new NotImplementedException();
	}


	public ContractView paper(UUID contractId, PaperConfirmation request) {
		throw new NotImplementedException();
	}


	public AddendumView previewAddendum(UUID mealId, AddendumInput request) {
		throw new NotImplementedException();
	}


	public AddendumView createAddendum(UUID mealId, UUID idempotencyKey, AddendumInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<AddendumView> addenda(UUID contractId, UUID mealId, AddendumStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	public AddendumView addendum(UUID addendumId) {
		throw new NotImplementedException();
	}


	public AddendumView confirmAddendum(UUID addendumId, OnlineConfirmation request) {
		throw new NotImplementedException();
	}


	public AddendumView paperAddendum(UUID addendumId, PaperConfirmation request) {
		throw new NotImplementedException();
	}


	public AddendumView cancelAddendum(UUID addendumId) {
		throw new NotImplementedException();
	}


	public CancellationView requestCancellation(UUID orderId, UUID idempotencyKey, CancellationInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<CancellationView> cancellations(UUID orderId, PageQuery page) {
		throw new NotImplementedException();
	}


	public CancellationView confirmCancellation(UUID requestId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	public MealCancellationView noShow(UUID mealId, UUID idempotencyKey, NoShowInput request) {
		throw new NotImplementedException();
	}


	public SettlementView settlement(UUID mealId) {
		throw new NotImplementedException();
	}


	public SettlementView close(UUID mealId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}
}
