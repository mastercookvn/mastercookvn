package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import mastercookvn.mastercookvn.contracts.AddendumApplication;
import mastercookvn.mastercookvn.contracts.ContractActivation;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class ContractFunding {
	private final ContractActivation activation;

	private final AddendumApplication addenda;

	private final mastercookvn.mastercookvn.contracts.SettlementReconciliation settlements;

	public ContractFunding(ContractActivation activation, AddendumApplication addenda,
			mastercookvn.mastercookvn.contracts.SettlementReconciliation settlements) {
		this.activation = activation;
		this.addenda = addenda;
		this.settlements = settlements;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void activateIfEligible(UUID contract) {
		activation.activateIfEligible(contract);
		addenda.applyFunded(contract);
		settlements.contract(contract);
	}
}
