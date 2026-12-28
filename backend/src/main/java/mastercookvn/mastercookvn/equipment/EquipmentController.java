package mastercookvn.mastercookvn.equipment;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "09. Equipment")
public class EquipmentController {
	private final EquipmentOperations service;

	public EquipmentController(EquipmentOperations service) {
		this.service = service;
	}


	@GetMapping("/equipment-types")
	@Operation(summary = "List equipment types", description = "Default sort: name,asc. Stock cannot be changed through the catalog.")
	@ApiAccess(value = {BRANCH_MANAGER, CONSULTANT, STOREKEEPER}, rules = "UC-DM-05; BR13")
	public PageResponse<EquipmentTypeView> types(@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean active, @Valid @ParameterObject PageQuery page) {
		return service.types(q, active, page);
	}


	@PostMapping("/equipment-types")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create an equipment type", description = "Initial stock is zero. Record a purchase to establish opening stock and its source.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-05; BR13")
	public EquipmentTypeView createType(@Valid @RequestBody EquipmentTypeInput request) {
		return service.createType(request);
	}


	@PutMapping("/equipment-types/{equipmentTypeId}")
	@Operation(summary = "Update or deactivate an equipment type", description = "New compensation prices do not change existing contract snapshots. There is no separate reserve-enabled flag.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-05; BR04; BR13")
	public EquipmentTypeView updateType(@PathVariable UUID equipmentTypeId,
			@Valid @RequestBody EquipmentTypeInput request) {
		return service.updateType(equipmentTypeId, request);
	}


	@GetMapping("/equipment-stock")
	@Operation(summary = "List current equipment stock", description = "Default sort: name,asc. owned = ready + inUse + damaged. Does not represent future availability; use availability checks for that.")
	@ApiAccess(value = {STOREKEEPER, CONSULTANT, ACCOUNTANT}, rules = "UC-KHO-05; BR07; BR13")
	public PageResponse<EquipmentStockView> stock(@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean belowMinimum, @Valid @ParameterObject PageQuery page) {
		return service.stock(q, belowMinimum, page);
	}


	@GetMapping("/equipment-purchases")
	@Operation(summary = "List equipment purchases", description = "Sort fields: enteredAt (default: descending), code. from and to are inclusive dates in Vietnam time.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-05; BR13")
	public PageResponse<EquipmentPurchaseView> purchases(@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(required = false) UUID equipmentTypeId,
			@Valid @ParameterObject PageQuery page) {
		return service.purchases(from, to, equipmentTypeId, page);
	}


	@PostMapping("/equipment-purchases")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Record an equipment purchase", description = "Increases owned and ready stock atomically. Reusing the same idempotency key must not increase stock twice.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-05; BR13")
	public EquipmentPurchaseView purchase(@RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody EquipmentPurchaseInput request) {
		return service.purchase(idempotencyKey, request);
	}


	@GetMapping("/equipment-purchases/{purchaseId}")
	@Operation(summary = "Get an equipment purchase")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-05; BR13")
	public EquipmentPurchaseView purchaseDetail(@PathVariable UUID purchaseId) {
		return service.purchaseDetail(purchaseId);
	}


	@GetMapping("/equipment-issues")
	@Operation(summary = "List equipment issues", description = "Default sort: startsAt,asc. Date filters use scheduled meal dates and include both endpoints.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-06; UC-KHO-07; BR13")
	public PageResponse<IssueView> issues(@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(required = false) EquipmentIssueStatus status,
			@Valid @ParameterObject PageQuery page) {
		return service.issues(from, to, status, page);
	}


	@PutMapping("/meals/{mealId}/equipment-issue")
	@Operation(summary = "Save a draft equipment issue", description = "At most one issue per meal. Does not move stock. Lines follow the reservation plan; deviations require plan and availability checks before confirmation.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-06; BR07; BR13")
	public IssueView draft(@PathVariable UUID mealId, @Valid @RequestBody IssueInput request) {
		return service.draft(mealId, request);
	}


	@GetMapping("/meals/{mealId}/equipment-issue")
	@Operation(summary = "Get a meal's equipment issue and return-count worksheet", description = "Returns issued quantities, issue-line IDs, and contract-snapshotted compensation prices so the storekeeper can prepare a return count before a count report exists. Never substitutes current catalog compensation prices. Returns 404 when no issue exists.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-06; BR13")
	public IssueView issueDetail(@PathVariable UUID mealId) {
		return service.issueDetail(mealId);
	}


	@GetMapping("/meals/{mealId}/equipment-issue-plan")
	@Operation(operationId = "issuePlan", summary = "Get reserved quantities for a meal's equipment issue", description = "Returns quantities keyed by equipment type ID, including manual quantities, before an issue exists. Returns an empty map for a meal without reservations.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-06; BR07; BR13")
	public Map<UUID, Integer> issuePlan(@PathVariable UUID mealId) {
		return service.issuePlan(mealId);
	}


	@PostMapping("/equipment-issues/{issueId}/cancellation")
	@Operation(summary = "Cancel a draft equipment issue", description = "Only a DRAFT issue can transition to CANCELLED. Retains the issue and its lines for audit; does not delete records, move stock, cancel the meal, or release its reservation. ISSUED and COUNTED issues return 409 and must follow recovery/counting instead. Repeating the same idempotent request does not change stock.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-06; BR07; BR13")
	public IssueView cancelDraft(@PathVariable UUID issueId, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
		return service.cancelDraft(issueId, idempotencyKey);
	}


	@PostMapping("/equipment-issues/{issueId}/confirmation")
	@Operation(summary = "Confirm an equipment issue", description = "Checks actual ready stock and moves it to inUse exactly once. Reservations must not be deducted a second time.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-06; BR07; BR13")
	public IssueView issue(@PathVariable UUID issueId, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
		return service.issue(issueId, idempotencyKey);
	}


	@PutMapping("/equipment-issues/{issueId}/count")
	@Operation(summary = "Save or confirm an equipment return count", description = "Requires an ISSUED issue for a meal awaiting count or cancelled after issue. Obtain issue-line IDs, issued quantities, and snapshotted compensation prices from the meal's equipment issue before creating the first count. Good + damaged + lost must equal issued quantities; customer-liable quantities cannot exceed damaged + lost. For each equipment type, combined damage and loss within the exemption threshold are fully exempt; above it, the threshold is not deducted again. confirm=true moves stock atomically once and preserves the cleaning reservation window. Served meals move to AWAITING_SETTLEMENT; cancelled meals remain CANCELLED.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-07; BR11; BR13; TS19; TS25")
	public CountView count(@PathVariable UUID issueId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody CountInput request) {
		return service.count(issueId, idempotencyKey, request);
	}


	@GetMapping("/equipment-issues/{issueId}/count")
	@Operation(summary = "Get an equipment return count", description = "Returns 404 when no count exists. Confirmed counts cannot be overwritten.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-07; BR13")
	public CountView countDetail(@PathVariable UUID issueId) {
		return service.countDetail(issueId);
	}


	@PostMapping("/equipment-types/{equipmentTypeId}/damage-handlings")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Restore or dispose of damaged equipment", description = "The quantity cannot exceed current damaged stock. RESTORE moves damaged stock to ready; DISPOSE reduces both damaged and owned stock. Direct stock editing is not supported.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-KHO-08; BR13")
	public DamageHandlingView handleDamage(@PathVariable UUID equipmentTypeId,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey, @Valid @RequestBody DamageHandlingInput request) {
		return service.handleDamage(equipmentTypeId, idempotencyKey, request);
	}


	@GetMapping("/equipment-types/{equipmentTypeId}/damage-handlings")
	@Operation(summary = "List damaged-equipment actions", description = "Default sort: occurredAt,desc.")
	@ApiAccess(value = {STOREKEEPER, ACCOUNTANT}, rules = "UC-KHO-08; BR13")
	public PageResponse<DamageHandlingView> damageHistory(@PathVariable UUID equipmentTypeId,
			@Valid @ParameterObject PageQuery page) {
		return service.damageHistory(equipmentTypeId, page);
	}
}
