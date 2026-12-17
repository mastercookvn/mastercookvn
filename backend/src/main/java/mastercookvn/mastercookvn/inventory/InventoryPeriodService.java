package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.inventory.InventoryLedger.toView;

import java.time.YearMonth;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryCountInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryLineView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.InventoryPeriodView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.OpeningInventoryInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.TargetFoodCostSuggestionView;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!api-review")
public class InventoryPeriodService {
	private final InventoryLedger ledger;

	private final InventoryCountEntry counts;

	private final InventoryPeriodQueries queries;

	@Lazy
	public InventoryPeriodService(InventoryLedger ledger, InventoryCountEntry counts, InventoryPeriodQueries queries) {
		this.ledger = ledger;
		this.counts = counts;
		this.queries = queries;
	}


	@Transactional(readOnly = true)
	public PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth,
			ApiTypes.InventoryPeriodStatus status, PageQuery page) {
		return queries.periods(fromMonth, toMonth, status, page);
	}


	@Transactional(readOnly = true)
	public InventoryPeriodView period(String month) {
		return queries.period(month);
	}


	@Transactional(readOnly = true)
	public PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page) {
		return queries.inventoryLines(month, page);
	}


	@Transactional
	public InventoryPeriodView opening(String month, OpeningInventoryInput request) {
		InventoryPeriod period = ledger.lockOrCreate(YearMonth.parse(month));
		requireNotClosed(period);
		counts.opening(period, request);
		return toView(period);
	}


	@Transactional
	public InventoryPeriodView count(String month, InventoryCountInput request) {
		InventoryPeriod period = ledger.lockOrCreate(YearMonth.parse(month));
		requireNotClosed(period);
		counts.count(period, request);
		return toView(period);
	}


	@Transactional(readOnly = true)
	public TargetFoodCostSuggestionView targetFoodCostSuggestion(String month) {
		return queries.targetFoodCostSuggestion(month);
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void lockForPurchaseChange(YearMonth month) {
		InventoryPeriod period = ledger.lockOrCreate(month);
		requireNotClosed(period);
		if (period.getStatus() == InventoryPeriodStatus.AWAITING_CLOSE) {
			period.setStatus(null);
		}
	}


	private static void requireNotClosed(InventoryPeriod period) {
		if (period.getStatus() == InventoryPeriodStatus.CLOSED) {
			throw new InventoryPeriodClosedException();
		}
	}
}
