package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.booking.BookingNotFoundException;
import mastercookvn.mastercookvn.booking.Meal;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class SettlementService {
	private final SettlementContext context;

	private final SettlementReconciliation reconciliation;

	private final SettlementRecords records;

	public SettlementService(SettlementContext context, SettlementReconciliation reconciliation,
			SettlementRecords records) {
		this.context = context;
		this.reconciliation = reconciliation;
		this.records = records;
	}


	public ContractDtos.SettlementView view(UUID meal) {
		var contract = context.readable(meal);
		reconciliation.contract(contract);
		return reconciliation.view(meal);
	}


	public ContractDtos.SettlementView close(UUID meal, UUID key) {
		context.accountant();
		var contract = context.readable(meal);
		var replay = records.replay(meal, key);
		if (replay != null) {
			return replay;
		}
		reconciliation.close(meal);
		reconciliation.contract(contract);
		var result = reconciliation.view(meal);
		records.remember(key, result);
		return result;
	}
}
