package mastercookvn.mastercookvn.inventory;

import java.time.YearMonth;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.inventory.InventoryDtos.IngredientPurchaseInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class IngredientPurchaseChanges {
	private final InventoryPeriodService periods;

	private final InventoryActors actors;

	private final BusinessClock clock;

	public IngredientPurchaseChanges(InventoryPeriodService periods, InventoryActors actors, BusinessClock clock) {
		this.periods = periods;
		this.actors = actors;
		this.clock = clock;
	}


	void lockMonth(YearMonth month) {
		periods.lockForPurchaseChange(month);
	}


	void lockMonths(IngredientPurchase purchase, IngredientPurchaseInput request) {
		YearMonth original = BusinessClock.monthOf(purchase.getEnteredAt());
		YearMonth target = BusinessClock.monthOf(request.enteredAt());
		periods.lockForPurchaseChange(original.isBefore(target) ? original : target);
		if (!original.equals(target)) {
			periods.lockForPurchaseChange(original.isBefore(target) ? target : original);
		}
	}


	void created(IngredientPurchase purchase, IngredientPurchaseInput request) {
		purchase.setEnteredBy(actors.current());
		applyHeader(purchase, request);
	}


	void updated(IngredientPurchase purchase, IngredientPurchaseInput request) {
		Account editor = actors.current();
		applyHeader(purchase, request);
		purchase.setUpdatedBy(editor);
		purchase.setUpdatedAt(clock.now());
	}


	private static void applyHeader(IngredientPurchase purchase, IngredientPurchaseInput request) {
		purchase.setEnteredAt(request.enteredAt());
		purchase.setSupplierName(request.supplierName().strip());
		purchase.setSupplierPhone(blankToNull(request.supplierPhone()));
		purchase.setNotes(blankToNull(request.notes()));
	}


	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}
}
