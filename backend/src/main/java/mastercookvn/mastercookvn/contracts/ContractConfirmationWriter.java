package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Account;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractConfirmationWriter {
	private final ContractWorkflowRecords records;

	private final ContractConfirmationStore store;

	private final ContractActivation activation;

	private final ContractBalances balances;

	public ContractConfirmationWriter(ContractWorkflowRecords records, ContractConfirmationStore store,
			ContractActivation activation, ContractBalances balances) {
		this.records = records;
		this.store = store;
		this.activation = activation;
		this.balances = balances;
	}


	public Contract lock(UUID id) {
		return records.lock(id);
	}


	public String version(Contract contract) {
		return balances.version(contract);
	}


	public ContractView online(Contract contract, Account actor) {
		store.online(contract.getId(), actor, version(contract));
		activation.activateIfEligible(contract.getId());
		return balances.view(contract);
	}


	public ContractView paper(Contract contract, Account actor, PaperConfirmation input) {
		store.paper(contract.getId(), actor, input);
		activation.activateIfEligible(contract.getId());
		return balances.view(contract);
	}
}
