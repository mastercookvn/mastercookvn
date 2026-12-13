package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.inventory.InventoryDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Inventory use cases. Purchases, counting, closing and price proposals live in separate services that share the
 * monthly stock picture through {@link InventoryLedger}.
 */
@Service
@Profile("!api-review")
public class InventoryService implements InventoryOperations {
	private final IngredientPurchaseService purchaseService;

	private final InventoryPeriodService periodService;

	private final InventoryClosingService closingService;

	private final PriceProposalService proposalService;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public InventoryService(IngredientPurchaseService purchaseService, InventoryPeriodService periodService,
			InventoryClosingService closingService, PriceProposalService proposalService) {
		this.purchaseService = purchaseService;
		this.periodService = periodService;
		this.closingService = closingService;
		this.proposalService = proposalService;
	}


	@Override
	public PageResponse<IngredientPurchaseView> purchases(LocalDate from, LocalDate to, String q, UUID ingredientId,
			PageQuery page) {
		return purchaseService.purchases(from, to, q, ingredientId, page);
	}


	@Override
	public IngredientPurchaseView purchase(UUID purchaseId) {
		return purchaseService.purchase(purchaseId);
	}


	@Override
	public IngredientPurchaseView createPurchase(UUID idempotencyKey, IngredientPurchaseInput request) {
		return purchaseService.createPurchase(idempotencyKey, request);
	}


	@Override
	public IngredientPurchaseView updatePurchase(UUID purchaseId, IngredientPurchaseInput request) {
		return purchaseService.updatePurchase(purchaseId, request);
	}


	@Override
	public PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth, InventoryPeriodStatus status,
			PageQuery page) {
		return periodService.periods(fromMonth, toMonth, status, page);
	}


	@Override
	public InventoryPeriodView period(String month) {
		return periodService.period(month);
	}


	@Override
	public InventoryPeriodView opening(String month, OpeningInventoryInput request) {
		return periodService.opening(month, request);
	}


	@Override
	public InventoryPeriodView count(String month, InventoryCountInput request) {
		return periodService.count(month, request);
	}


	@Override
	public InventoryPeriodView close(String month, UUID idempotencyKey) {
		return closingService.close(month, idempotencyKey);
	}


	@Override
	public InventoryPeriodView returnToCount(String month, CountReturnInput request) {
		return closingService.returnToCount(month, request);
	}


	@Override
	public TargetFoodCostSuggestionView targetFoodCostSuggestion(String month) {
		return periodService.targetFoodCostSuggestion(month);
	}


	@Override
	public PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page) {
		return periodService.inventoryLines(month, page);
	}


	@Override
	public PeriodReopenView reopen(String month, UUID idempotencyKey, PeriodReopenInput request) {
		return closingService.reopen(month, idempotencyKey, request);
	}


	@Override
	public PageResponse<PriceProposalBatchView> batches(PageQuery page) {
		return proposalService.batches(page);
	}


	@Override
	public PriceProposalBatchView ensureCurrent() {
		return proposalService.ensureCurrent(PriceProposalSource.ON_DEMAND);
	}


	@Override
	public PriceProposalBatchView batch(UUID batchId) {
		return proposalService.batch(batchId);
	}


	@Override
	public PageResponse<PriceProposalLineView> proposalLines(UUID batchId, Boolean processed, PageQuery page) {
		return proposalService.proposalLines(batchId, processed, page);
	}


	@Override
	public PriceProposalLineView decision(UUID lineId, UUID idempotencyKey, PriceDecisionInput request) {
		return proposalService.decision(lineId, idempotencyKey, request);
	}
}
