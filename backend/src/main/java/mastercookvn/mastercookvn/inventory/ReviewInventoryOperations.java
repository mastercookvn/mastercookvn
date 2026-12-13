package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import mastercookvn.mastercookvn.inventory.InventoryDtos.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("api-review")
public class ReviewInventoryOperations implements InventoryOperations {
	@Override
	public PageResponse<IngredientPurchaseView> purchases(LocalDate from, LocalDate to, String q, UUID ingredientId, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public IngredientPurchaseView purchase(UUID purchaseId) {
		throw new NotImplementedException();
	}


	@Override
	public IngredientPurchaseView createPurchase(UUID idempotencyKey, IngredientPurchaseInput request) {
		throw new NotImplementedException();
	}


	@Override
	public IngredientPurchaseView updatePurchase(UUID purchaseId, IngredientPurchaseInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<InventoryPeriodView> periods(String fromMonth, String toMonth, InventoryPeriodStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public InventoryPeriodView period(String month) {
		throw new NotImplementedException();
	}


	@Override
	public InventoryPeriodView opening(String month, OpeningInventoryInput request) {
		throw new NotImplementedException();
	}


	@Override
	public InventoryPeriodView count(String month, InventoryCountInput request) {
		throw new NotImplementedException();
	}


	@Override
	public InventoryPeriodView close(String month, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	@Override
	public InventoryPeriodView returnToCount(String month, CountReturnInput request) {
		throw new NotImplementedException();
	}


	@Override
	public TargetFoodCostSuggestionView targetFoodCostSuggestion(String month) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<InventoryLineView> inventoryLines(String month, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public PeriodReopenView reopen(String month, UUID idempotencyKey, PeriodReopenInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<PriceProposalBatchView> batches(PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public PriceProposalBatchView ensureCurrent() {
		throw new NotImplementedException();
	}


	@Override
	public PriceProposalBatchView batch(UUID batchId) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<PriceProposalLineView> proposalLines(UUID batchId, Boolean processed, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public PriceProposalLineView decision(UUID lineId, UUID idempotencyKey, PriceDecisionInput request) {
		throw new NotImplementedException();
	}
}
