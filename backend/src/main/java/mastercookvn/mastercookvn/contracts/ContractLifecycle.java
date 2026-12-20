package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractLifecycle {
	private final CancellationService cancellations;

	private final SettlementService settlements;

	public ContractLifecycle(CancellationService cancellations, SettlementService settlements) {
		this.cancellations = cancellations;
		this.settlements = settlements;
	}


	public ContractDtos.CancellationView request(UUID order, UUID key, ContractDtos.CancellationInput input) {
		return cancellations.request(order, key, input);
	}


	public PageResponse<ContractDtos.CancellationView> list(UUID order, PageQuery page) {
		return cancellations.list(order, page);
	}


	public ContractDtos.CancellationView confirm(UUID request, UUID key) {
		return cancellations.confirm(request, key);
	}


	public ContractDtos.MealCancellationView noShow(UUID meal, UUID key, ContractDtos.NoShowInput input) {
		return cancellations.noShow(meal, key, input);
	}


	public ContractDtos.SettlementView settlement(UUID meal) {
		return settlements.view(meal);
	}


	public ContractDtos.SettlementView close(UUID meal, UUID key) {
		return settlements.close(meal, key);
	}
}
