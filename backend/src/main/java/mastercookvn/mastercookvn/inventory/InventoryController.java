package mastercookvn.mastercookvn.inventory;

import java.time.LocalDate;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.inventory.InventoryDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "08. Ingredients, monthly inventory and prices")
public class InventoryController {
	private final InventoryOperations service;

	public InventoryController(InventoryOperations service) {
		this.service = service;
	}


	@GetMapping("/ingredient-purchases")
	@Operation(summary = "List ingredient purchases", description = "Sort fields: enteredAt (default: descending), code. Dates are inclusive in Vietnam time. q searches purchase codes and supplier names.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-01; BR05; BR06")
	public PageResponse<IngredientPurchaseView> purchases(@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(required = false) String q,
			@RequestParam(required = false) UUID ingredientId, @Valid @ParameterObject PageQuery page) {
		return service.purchases(from, to, q, ingredientId, page);
	}


	@GetMapping("/ingredient-purchases/{purchaseId}")
	@Operation(summary = "Get an ingredient purchase")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-01; BR06")
	public IngredientPurchaseView purchase(@PathVariable UUID purchaseId) {
		return service.purchase(purchaseId);
	}


	@PostMapping("/ingredient-purchases")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Record an ingredient purchase", description = "Not linked to a meal; ingredients are not deducted per event. Each line unit must equal the ingredient's standard unit. Purchases dated in a closed month return 409; a purchase in a month whose count was submitted returns that period to draft for recounting. Replaying the same Idempotency-Key returns the original purchase.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-01; BR05; BR06")
	public IngredientPurchaseView createPurchase(@RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody IngredientPurchaseInput request) {
		return service.createPurchase(idempotencyKey, request);
	}


	@PutMapping("/ingredient-purchases/{purchaseId}")
	@Operation(summary = "Update an ingredient purchase in an open period", description = "Checks both the original period and the period containing the new date; either period returns 409 when closed and returns to draft when its count was submitted. Replaces all lines and records who made the change.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-01; BR06")
	public IngredientPurchaseView updatePurchase(@PathVariable UUID purchaseId,
			@Valid @RequestBody IngredientPurchaseInput request) {
		return service.updatePurchase(purchaseId, request);
	}


	@GetMapping("/inventory-periods")
	@Operation(summary = "List inventory periods", description = "Default sort: month,desc. fromMonth and toMonth use YYYY-MM and include both endpoints.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-02; UC-KHO-03; BR06")
	public PageResponse<InventoryPeriodView> periods(
			@RequestParam(required = false) @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String fromMonth,
			@RequestParam(required = false) @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String toMonth,
			@RequestParam(required = false) InventoryPeriodStatus status, @Valid @ParameterObject PageQuery page) {
		return service.periods(fromMonth, toMonth, status, page);
	}


	@GetMapping("/inventory-periods/{month}")
	@Operation(summary = "Get an inventory period summary", description = "Months use Asia/Ho_Chi_Minh. Food cost and ingredient margin are undefined until the period is closed.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-03; BR06")
	public InventoryPeriodView period(@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month) {
		return service.period(month);
	}


	@GetMapping("/inventory-periods/{month}/target-food-cost-suggestion")
	@Operation(summary = "Suggest a target food cost from a closed inventory period", description = "Read-only suggestion for the month after the selected source period; does not update settings or schedule a change. Returns the current target and the source period's positive actual food cost as the suggested target. The suggestion is null if the source period is not closed, food revenue is zero, or actual food cost is not positive. The manager may keep, adjust, or accept the target manually through business settings. Future-effective acceptance and reopened-source handling remain pending specification review.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-KHO-03; UC-DM-07; BR06")
	public TargetFoodCostSuggestionView targetFoodCostSuggestion(
			@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month) {
		return service.targetFoodCostSuggestion(month);
	}


	@GetMapping("/inventory-periods/{month}/lines")
	@Operation(summary = "List inventory count lines", description = "Default sort: ingredientName,asc. Includes all ingredients. Uncounted quantities are null, not zero.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-02; BR06")
	public PageResponse<InventoryLineView> inventoryLines(
			@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
			@Valid @ParameterObject PageQuery page) {
		return service.inventoryLines(month, page);
	}


	@PutMapping("/inventory-periods/{month}/opening-stock")
	@Operation(summary = "Set opening stock for the first inventory period", description = "Only available while no earlier period exists. Later periods inherit the previous closing stock and cannot override it. Opening value is quantity times unit price, rounded to whole VND.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-02; BR06")
	public InventoryPeriodView opening(@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
			@Valid @RequestBody OpeningInventoryInput request) {
		return service.opening(month, request);
	}


	@PutMapping("/inventory-periods/{month}/count")
	@Operation(summary = "Save an inventory count", description = "Upserts submitted lines and preserves others to support entry across multiple pages. Requires the previous month to be closed, except for the first period. submit=false keeps the period in draft; submit=true requires a count for every listed ingredient and moves the period to AWAITING_CLOSE. Closing quantities cannot exceed opening stock plus purchases; positive stock requires a recorded source.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-02; BR06")
	public InventoryPeriodView count(@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
			@Valid @RequestBody InventoryCountInput request) {
		return service.count(month, request);
	}


	@PostMapping("/inventory-periods/{month}/closure")
	@Operation(summary = "Close an inventory period atomically", description = "Requires AWAITING_CLOSE, a closed previous month, and every meal starting in the month to be served with a dish amount. Food revenue sums dish amounts of meals awaiting count, awaiting settlement or completed. Uses monthly weighted-average valuation and locks source records. Actual food cost is null when food revenue is zero. Does not automatically update the target food cost. Replaying the same Idempotency-Key returns the closed period.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-KHO-03; BR06")
	public InventoryPeriodView close(@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey) {
		return service.close(month, idempotencyKey);
	}


	@PostMapping("/inventory-periods/{month}/count-return")
	@Operation(summary = "Return a submitted count to the storekeeper", description = "Moves an AWAITING_CLOSE period back to draft so purchases or counts can be corrected, and records the reason. Closed periods must be reopened instead.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-KHO-03; UC-KHO-02; BR06")
	public InventoryPeriodView returnToCount(@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
			@Valid @RequestBody CountReturnInput request) {
		return service.returnToCount(month, request);
	}


	@PostMapping("/inventory-periods/{month}/reopening")
	@Operation(summary = "Reopen the latest closed inventory period", description = "Only the most recently closed period can be reopened. It returns to draft, and later periods return to draft because their opening stock depends on it; they must be closed again in order. Records the reason and who reopened it. Accountant access is a proposal pending review.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-KHO-03; BR06")
	public PeriodReopenView reopen(@PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey, @Valid @RequestBody PeriodReopenInput request) {
		return service.reopen(month, idempotencyKey, request);
	}


	@GetMapping("/price-proposal-batches")
	@Operation(summary = "List price proposal batches", description = "Default sort: month,desc. GET never creates batches. Missing batches are created through the current-month command or the same scheduled operation.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-KHO-04; BR05")
	public PageResponse<PriceProposalBatchView> batches(@Valid @ParameterObject PageQuery page) {
		return service.batches(page);
	}


	@PostMapping("/price-proposal-batches/current")
	@Operation(summary = "Get or create the current month's price proposal batch", description = "Returns the existing batch or creates it once. Calculations remain anchored to the start of the month even when run late. Arbitrary months cannot be selected.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-KHO-04; BR05")
	public PriceProposalBatchView ensureCurrent() {
		return service.ensureCurrent();
	}


	@GetMapping("/price-proposal-batches/{batchId}")
	@Operation(summary = "Get a price proposal batch")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-KHO-04; BR05")
	public PriceProposalBatchView batch(@PathVariable UUID batchId) {
		return service.batch(batchId);
	}


	@GetMapping("/price-proposal-batches/{batchId}/lines")
	@Operation(summary = "List price proposal lines", description = "Default sort: ingredientName,asc. processed=false selects lines without a decision.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-KHO-04; BR05")
	public PageResponse<PriceProposalLineView> proposalLines(@PathVariable UUID batchId,
			@RequestParam(required = false) Boolean processed, @Valid @ParameterObject PageQuery page) {
		return service.proposalLines(batchId, processed, page);
	}


	@PostMapping("/price-proposal-lines/{lineId}/decision")
	@Operation(summary = "Accept, adjust, or skip a price proposal", description = "Only undecided lines can be processed. ACCEPTED and ADJUSTED update the ingredient's current price. Dish selling prices do not change automatically; review affected dishes with GET /api/v1/ingredients/{ingredientId}/affected-dishes and update their prices separately. Replaying the same Idempotency-Key returns the recorded decision.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-KHO-04; BR04; BR05")
	public PriceProposalLineView decision(@PathVariable UUID lineId,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey, @Valid @RequestBody PriceDecisionInput request) {
		return service.decision(lineId, idempotencyKey, request);
	}
}
