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
	private final ContractDocuments documents;

	private final ContractQueries queries;

	private final ContractLifecycle cancellations;

	private final AddendumService addenda;

	public ContractService(@org.springframework.context.annotation.Lazy ContractDocuments documents,
			@org.springframework.context.annotation.Lazy ContractQueries queries,
			@org.springframework.context.annotation.Lazy ContractLifecycle cancellations,
			@org.springframework.context.annotation.Lazy AddendumService addenda) {
		this.documents = documents;
		this.queries = queries;
		this.cancellations = cancellations;
		this.addenda = addenda;
	}


	public ContractView preview(UUID orderId, IssueContractInput request) {
		return documents.preview(orderId, request);
	}


	public ContractView issue(UUID orderId, UUID idempotencyKey, IssueContractInput request) {
		return documents.issue(orderId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public PageResponse<ContractSummary> contracts(ContractStatus status, UUID orderId, String q, PageQuery page) {
		return queries.contracts(status, orderId, q, page);
	}


	@org.springframework.transaction.annotation.Transactional
	public ContractView contract(UUID contractId) {
		return queries.contract(contractId);
	}


	@org.springframework.transaction.annotation.Transactional
	public ContractView confirm(UUID contractId, OnlineConfirmation request) {
		return documents.confirm(contractId, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public ContractView paper(UUID contractId, PaperConfirmation request) {
		return documents.paper(contractId, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public AddendumView previewAddendum(UUID mealId, AddendumInput request) {
		return addenda.preview(mealId, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public AddendumView createAddendum(UUID mealId, UUID idempotencyKey, AddendumInput request) {
		return addenda.create(mealId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public PageResponse<AddendumView> addenda(UUID contractId, UUID mealId, AddendumStatus status, PageQuery page) {
		return addenda.list(contractId, mealId, status, page);
	}


	@org.springframework.transaction.annotation.Transactional
	public AddendumView addendum(UUID addendumId) {
		return addenda.read(addendumId);
	}


	@org.springframework.transaction.annotation.Transactional
	public AddendumView confirmAddendum(UUID addendumId, OnlineConfirmation request) {
		return addenda.online(addendumId, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public AddendumView paperAddendum(UUID addendumId, PaperConfirmation request) {
		return addenda.paper(addendumId, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public AddendumView cancelAddendum(UUID addendumId) {
		return addenda.cancel(addendumId);
	}


	@org.springframework.transaction.annotation.Transactional
	public CancellationView requestCancellation(UUID orderId, UUID idempotencyKey, CancellationInput request) {
		return cancellations.request(orderId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public PageResponse<CancellationView> cancellations(UUID orderId, PageQuery page) {
		return cancellations.list(orderId, page);
	}


	@org.springframework.transaction.annotation.Transactional
	public CancellationView confirmCancellation(UUID requestId, UUID idempotencyKey) {
		return cancellations.confirm(requestId, idempotencyKey);
	}


	@org.springframework.transaction.annotation.Transactional
	public MealCancellationView noShow(UUID mealId, UUID idempotencyKey, NoShowInput request) {
		return cancellations.noShow(mealId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public SettlementView settlement(UUID mealId) {
		return cancellations.settlement(mealId);
	}


	@org.springframework.transaction.annotation.Transactional
	public SettlementView close(UUID mealId, UUID idempotencyKey) {
		return cancellations.close(mealId, idempotencyKey);
	}
}
