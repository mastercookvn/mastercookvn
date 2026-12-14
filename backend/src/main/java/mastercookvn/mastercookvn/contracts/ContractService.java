package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

/**
 * Contract use cases. Contracts are issued by {@link ContractIssuance} when an order is accepted; lookup is served by
 * {@link ContractQueryService}. Confirmation, addenda, cancellation and settlement are not implemented yet.
 */
@Service
@Profile("!api-review")
public class ContractService implements ContractOperations {
	private final ContractQueryService queries;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public ContractService(ContractQueryService queries) {
		this.queries = queries;
	}


	@Override
	public ContractView preview(UUID orderId, IssueContractInput request) {
		throw new NotImplementedException();
	}


	@Override
	public ContractView issue(UUID orderId, UUID idempotencyKey, IssueContractInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<ContractSummary> contracts(ContractStatus status, UUID orderId, String q, PageQuery page) {
		return queries.contracts(status, orderId, q, page);
	}


	@Override
	public ContractView contract(UUID contractId) {
		return queries.contract(contractId);
	}


	@Override
	public ContractView confirm(UUID contractId, OnlineConfirmation request) {
		throw new NotImplementedException();
	}


	@Override
	public ContractView paper(UUID contractId, PaperConfirmation request) {
		throw new NotImplementedException();
	}


	@Override
	public AddendumView previewAddendum(UUID mealId, AddendumInput request) {
		throw new NotImplementedException();
	}


	@Override
	public AddendumView createAddendum(UUID mealId, UUID idempotencyKey, AddendumInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<AddendumView> addenda(UUID contractId, UUID mealId, AddendumStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public AddendumView addendum(UUID addendumId) {
		throw new NotImplementedException();
	}


	@Override
	public AddendumView confirmAddendum(UUID addendumId, OnlineConfirmation request) {
		throw new NotImplementedException();
	}


	@Override
	public AddendumView paperAddendum(UUID addendumId, PaperConfirmation request) {
		throw new NotImplementedException();
	}


	@Override
	public AddendumView cancelAddendum(UUID addendumId) {
		throw new NotImplementedException();
	}


	@Override
	public CancellationView requestCancellation(UUID orderId, UUID idempotencyKey, CancellationInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<CancellationView> cancellations(UUID orderId, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public CancellationView confirmCancellation(UUID requestId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	@Override
	public MealCancellationView noShow(UUID mealId, UUID idempotencyKey, NoShowInput request) {
		throw new NotImplementedException();
	}


	@Override
	public SettlementView settlement(UUID mealId) {
		throw new NotImplementedException();
	}


	@Override
	public SettlementView close(UUID mealId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}
}
