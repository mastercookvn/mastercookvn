package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.inventory.InventoryDtos.*;

@Service
public class InventoryService {
	public PageResponse<IngredientPurchaseView> purchases(LocalDate from, LocalDate to, String q, UUID ingredientId,
			PageQuery page) {
		throw new NotImplementedException();
	}


	public IngredientPurchaseView purchase(UUID purchaseId) {
		throw new NotImplementedException();
	}


	public IngredientPurchaseView createPurchase(UUID idempotencyKey, IngredientPurchaseInput request) {
		throw new NotImplementedException();
	}


	public IngredientPurchaseView updatePurchase(UUID purchaseId, IngredientPurchaseInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth, InventoryPeriodStatus status,
			PageQuery page) {
		throw new NotImplementedException();
	}


	public InventoryPeriodView period(String month) {
		throw new NotImplementedException();
	}


	public InventoryPeriodView opening(String month, OpeningInventoryInput request) {
		throw new NotImplementedException();
	}


	public InventoryPeriodView count(String month, InventoryCountInput request) {
		throw new NotImplementedException();
	}


	public InventoryPeriodView close(String month, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	public TargetFoodCostSuggestionView targetFoodCostSuggestion(String month) {
		throw new NotImplementedException();
	}


	public PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page) {
		throw new NotImplementedException();
	}


	public PeriodReopenView reopen(String month, UUID idempotencyKey, PeriodReopenInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<PriceProposalBatchView> batches(PageQuery page) {
		throw new NotImplementedException();
	}


	public PriceProposalBatchView ensureCurrent() {
		throw new NotImplementedException();
	}


	public PriceProposalBatchView batch(UUID batchId) {
		throw new NotImplementedException();
	}


	public PageResponse<PriceProposalLineView> proposalLines(UUID batchId, Boolean processed, PageQuery page) {
		throw new NotImplementedException();
	}


	public PriceProposalLineView decision(UUID lineId, UUID idempotencyKey, PriceDecisionInput request) {
		throw new NotImplementedException();
	}
}
