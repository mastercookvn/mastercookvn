package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.inventory.InventoryDtos.*;

/** Inventory use cases behind the API: purchases, monthly periods and price proposals. */
public interface InventoryOperations {
	PageResponse<IngredientPurchaseView> purchases(LocalDate from, LocalDate to, String q, UUID ingredientId, PageQuery page);

	IngredientPurchaseView purchase(UUID purchaseId);

	IngredientPurchaseView createPurchase(UUID idempotencyKey, IngredientPurchaseInput request);

	IngredientPurchaseView updatePurchase(UUID purchaseId, IngredientPurchaseInput request);

	PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth, InventoryPeriodStatus status, PageQuery page);

	InventoryPeriodView period(String month);

	InventoryPeriodView opening(String month, OpeningInventoryInput request);

	InventoryPeriodView count(String month, InventoryCountInput request);

	InventoryPeriodView close(String month, UUID idempotencyKey);

	InventoryPeriodView returnToCount(String month, CountReturnInput request);

	TargetFoodCostSuggestionView targetFoodCostSuggestion(String month);

	PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page);

	PeriodReopenView reopen(String month, UUID idempotencyKey, PeriodReopenInput request);

	PageResponse<PriceProposalBatchView> batches(PageQuery page);

	PriceProposalBatchView ensureCurrent();

	PriceProposalBatchView batch(UUID batchId);

	PageResponse<PriceProposalLineView> proposalLines(UUID batchId, Boolean processed, PageQuery page);

	PriceProposalLineView decision(UUID lineId, UUID idempotencyKey, PriceDecisionInput request);
}
