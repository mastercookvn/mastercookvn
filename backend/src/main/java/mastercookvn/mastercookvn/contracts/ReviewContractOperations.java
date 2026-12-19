package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

@Service
@Profile("api-review")
public class ReviewContractOperations implements ContractOperations {
	public ContractView preview(UUID id, IssueContractInput request) {
		throw new NotImplementedException();
	}


	public ContractView issue(UUID id, UUID key, IssueContractInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<ContractSummary> contracts(ContractStatus status, UUID id, String q, PageQuery page) {
		throw new NotImplementedException();
	}


	public ContractView contract(UUID id) {
		throw new NotImplementedException();
	}


	public ContractView confirm(UUID id, OnlineConfirmation request) {
		throw new NotImplementedException();
	}


	public ContractView paper(UUID id, PaperConfirmation request) {
		throw new NotImplementedException();
	}


	public AddendumView previewAddendum(UUID id, AddendumInput request) {
		throw new NotImplementedException();
	}


	public AddendumView createAddendum(UUID id, UUID key, AddendumInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<AddendumView> addenda(UUID id, UUID meal, AddendumStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	public AddendumView addendum(UUID id) {
		throw new NotImplementedException();
	}


	public AddendumView confirmAddendum(UUID id, OnlineConfirmation request) {
		throw new NotImplementedException();
	}


	public AddendumView paperAddendum(UUID id, PaperConfirmation request) {
		throw new NotImplementedException();
	}


	public AddendumView cancelAddendum(UUID id) {
		throw new NotImplementedException();
	}


	public CancellationView requestCancellation(UUID id, UUID key, CancellationInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<CancellationView> cancellations(UUID id, PageQuery page) {
		throw new NotImplementedException();
	}


	public CancellationView confirmCancellation(UUID id, UUID key) {
		throw new NotImplementedException();
	}


	public MealCancellationView noShow(UUID id, UUID key, NoShowInput request) {
		throw new NotImplementedException();
	}


	public SettlementView settlement(UUID id) {
		throw new NotImplementedException();
	}


	public SettlementView close(UUID id, UUID key) {
		throw new NotImplementedException();
	}
}
