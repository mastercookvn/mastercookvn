package mastercookvn.mastercookvn.inventory;

import java.time.YearMonth;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseInput;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseView;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PurchaseFilter;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!api-review")
public class IngredientPurchaseService {
	private final IngredientPurchaseRepository purchases;

	private final IngredientPurchaseRecords records;

	private final IngredientPurchaseLines lines;

	private final IngredientPurchaseChanges changes;

	@Lazy
	public IngredientPurchaseService(IngredientPurchaseRepository purchases, IngredientPurchaseRecords records,
			IngredientPurchaseLines lines, IngredientPurchaseChanges changes) {
		this.purchases = purchases;
		this.records = records;
		this.lines = lines;
		this.changes = changes;
	}


	@Transactional(readOnly = true)
	public PageResponse<IngredientPurchaseView> purchases(PurchaseFilter filter, PageQuery page) {
		return records.search(filter, page);
	}


	@Transactional(readOnly = true)
	public IngredientPurchaseView purchase(UUID purchaseId) {
		return records.detail(purchaseId);
	}


	@Transactional
	public IngredientPurchaseView createPurchase(UUID idempotencyKey, IngredientPurchaseInput request) {
		YearMonth month = BusinessClock.monthOf(request.enteredAt());
		changes.lockMonth(month);
		var replay = purchases.findByIdempotencyKey(idempotencyKey);
		if (replay.isPresent()) {
			return purchase(replay.get().getId());
		}
		var ingredients = lines.resolve(request.lines());
		IngredientPurchase purchase = new IngredientPurchase();
		purchase.setCode(records.nextCode(month));
		changes.created(purchase, request);
		purchase.setIdempotencyKey(idempotencyKey);
		purchases.save(purchase);
		return IngredientPurchaseRecords.view(purchase, lines.save(purchase, request.lines(), ingredients));
	}


	@Transactional
	public IngredientPurchaseView updatePurchase(UUID purchaseId, IngredientPurchaseInput request) {
		IngredientPurchase purchase = purchases.findByIdForUpdate(purchaseId)
				.orElseThrow(IngredientPurchaseNotFoundException::new);
		changes.lockMonths(purchase, request);
		var ingredients = lines.resolve(request.lines());
		changes.updated(purchase, request);
		lines.delete(purchase.getId());
		return IngredientPurchaseRecords.view(purchase, lines.save(purchase, request.lines(), ingredients));
	}
}
