package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractDocuments {
	private final ContractIssuance issuance;

	private final ContractConfirmations confirmations;

	public ContractDocuments(ContractIssuance issuance, ContractConfirmations confirmations) {
		this.issuance = issuance;
		this.confirmations = confirmations;
	}


	public ContractView preview(UUID order, IssueContractInput input) {
		return issuance.preview(order, input);
	}


	public ContractView issue(UUID order, UUID key, IssueContractInput input) {
		return issuance.acceptAndIssue(order, key, input);
	}


	public ContractView confirm(UUID id, OnlineConfirmation input) {
		return confirmations.online(id, input);
	}


	public ContractView paper(UUID id, PaperConfirmation input) {
		return confirmations.paper(id, input);
	}
}
