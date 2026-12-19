package mastercookvn.mastercookvn.contracts;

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
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "05. Contracts, addenda and cancellations")
public class ContractController {
	private final ContractOperations service;

	public ContractController(ContractOperations service) {
		this.service = service;
	}


	@PostMapping("/orders/{orderId}/contract-preview")
	@Operation(summary = "Preview a contract", description = "Calculates prices and proposed snapshot content without issuing or saving a contract or changing the hold deadline.")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-01; BR01; BR04; BR07; BR08")
	public ContractView preview(@PathVariable UUID orderId, @Valid @RequestBody IssueContractInput request) {
		return service.preview(orderId, request);
	}


	@PostMapping("/orders/{orderId}/contract")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Accept an order and issue its contract", description = "Compatibility adapter for atomic acceptance. Creates one immutable contract and every temporary hold together. Signing and deposit share the hold deadline; quotation validity never extends it.")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-01; BR01; BR04; BR07; BR08; TS05; TS06")
	public ContractView issue(@PathVariable UUID orderId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody IssueContractInput request) {
		return service.issue(orderId, idempotencyKey, request);
	}


	@GetMapping("/contracts")
	@Operation(summary = "Search contracts", description = "Sort fields: issuedAt (default: descending), number. Internal users may use q to search customer names, phone numbers, or contract numbers.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-DT-06; BR02; BR11")
	public PageResponse<ContractSummary> contracts(@RequestParam(required = false) ContractStatus status,
			@RequestParam(required = false) UUID orderId, @RequestParam(required = false) String q,
			@Valid @ParameterObject PageQuery page) {
		return service.contracts(status, orderId, q, page);
	}


	@GetMapping("/contracts/{contractId}")
	@Operation(summary = "Get a contract and its balances", description = "The original contract is immutable. Current amounts after addenda are reported separately.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-DT-06; BR01; BR04; BR11")
	public ContractView contract(@PathVariable UUID contractId) {
		return service.contract(contractId);
	}


	@PostMapping("/contracts/{contractId}/online-confirmation")
	@Operation(summary = "Confirm a contract online", description = "Checks content version, customer ownership, and the hold deadline. Does not require an OTP or digital signature.")
	@ApiAccess(value = CUSTOMER, owner = true, rules = "UC-HD-02; BR02; BR07; BR08")
	public ContractView confirm(@PathVariable UUID contractId, @Valid @RequestBody OnlineConfirmation request) {
		return service.confirm(contractId, request);
	}


	@PostMapping("/contracts/{contractId}/paper-confirmation")
	@Operation(summary = "Record a paper contract confirmation")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-02; BR08")
	public ContractView paper(@PathVariable UUID contractId, @Valid @RequestBody PaperConfirmation request) {
		return service.paper(contractId, request);
	}


	@PostMapping("/meals/{mealId}/addendum-preview")
	@Operation(summary = "Preview an addendum", description = "Requires at least one change. Cannot change dates or services or increase the number of dishes. Resources are rechecked when the addendum is applied.")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-05; BR09; TS11–TS13")
	public AddendumView previewAddendum(@PathVariable UUID mealId, @Valid @RequestBody AddendumInput request) {
		return service.previewAddendum(mealId, request);
	}


	@PostMapping("/meals/{mealId}/addenda")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create an addendum", description = "At most one pending addendum per meal. Changes apply only after confirmation and any required extra deposit. An increase of more than three tables requires a deposit of 50% of the added value.")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-05; BR09")
	public AddendumView createAddendum(@PathVariable UUID mealId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody AddendumInput request) {
		return service.createAddendum(mealId, idempotencyKey, request);
	}


	@GetMapping("/contracts/{contractId}/addenda")
	@Operation(summary = "List contract addenda", description = "Sort fields: createdAt (default: descending), number.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-DT-06; UC-HD-05; BR09")
	public PageResponse<AddendumView> addenda(@PathVariable UUID contractId,
			@RequestParam(required = false) UUID mealId, @RequestParam(required = false) AddendumStatus status,
			@Valid @ParameterObject PageQuery page) {
		return service.addenda(contractId, mealId, status, page);
	}


	@GetMapping("/addenda/{addendumId}")
	@Operation(summary = "Get an addendum")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-HD-05; BR09")
	public AddendumView addendum(@PathVariable UUID addendumId) {
		return service.addendum(addendumId);
	}


	@PostMapping("/addenda/{addendumId}/online-confirmation")
	@Operation(summary = "Confirm an addendum online")
	@ApiAccess(value = CUSTOMER, owner = true, rules = "UC-HD-05; BR09")
	public AddendumView confirmAddendum(@PathVariable UUID addendumId, @Valid @RequestBody OnlineConfirmation request) {
		return service.confirmAddendum(addendumId, request);
	}


	@PostMapping("/addenda/{addendumId}/paper-confirmation")
	@Operation(summary = "Record a paper addendum confirmation")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-05; BR09")
	public AddendumView paperAddendum(@PathVariable UUID addendumId, @Valid @RequestBody PaperConfirmation request) {
		return service.paperAddendum(addendumId, request);
	}


	@PostMapping("/addenda/{addendumId}/cancellation")
	@Operation(summary = "Cancel a pending addendum", description = "Does not change the original meal. Applied addenda cannot be cancelled.")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-05; BR09")
	public AddendumView cancelAddendum(@PathVariable UUID addendumId) {
		return service.cancelAddendum(addendumId);
	}


	@PostMapping("/orders/{orderId}/cancellation-requests")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Request an order withdrawal or meal cancellation", description = "Also supports withdrawing an entire PENDING order without a contract: select all its meals. Cancellation before any deposit is free; no contract or payment is required. Contracted orders may select individual unserved meals or all remaining unserved meals. Rejects meals where service has begun or finished. Persists requestedAt using server time immediately. Later confirmation uses this timestamp, not processing time. Resources remain reserved until confirmation. Partial withdrawal of a pending order, unconfirmed request lifetime, and single-step no-deposit cancellation remain pending specification review.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT}, owner = true, rules = "UC-HD-06; BR08; BR10; BR11")
	public CancellationView requestCancellation(@PathVariable UUID orderId,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey, @Valid @RequestBody CancellationInput request) {
		return service.requestCancellation(orderId, idempotencyKey, request);
	}


	@GetMapping("/orders/{orderId}/cancellation-requests")
	@Operation(summary = "List cancellation requests", description = "Default sort: requestedAt,desc.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-HD-06; BR10")
	public PageResponse<CancellationView> cancellations(@PathVariable UUID orderId,
			@Valid @ParameterObject PageQuery page) {
		return service.cancellations(orderId, page);
	}


	@PostMapping("/cancellation-requests/{requestId}/confirmation")
	@Operation(summary = "Confirm an order withdrawal or meal cancellation", description = "Requester confirmation by the customer or consultant, not staff approval. Uses the saved request timestamp and calculation; changed statuses or amounts return 409 for review. Rechecks that service has not begun and rejects meals where service has begun or finished. Cancellation before deposit has no fee. Withdrawing an entire pending order marks the order and its meals CANCELLED without requiring a contract. Otherwise, cancelling selected meals leaves other meals unchanged; the contract becomes CANCELLED only if all its meals are cancelled. Releases unissued resource holds and cancels staff assignments; issued equipment still requires recovery/counting and the cleaning window. Refunds are recorded separately. Cancelled meals remain CANCELLED after counting and settlement.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT}, owner = true, rules = "UC-HD-06; BR10; BR11; TS19")
	public CancellationView confirmCancellation(@PathVariable UUID requestId,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey) {
		return service.confirmCancellation(requestId, idempotencyKey);
	}


	@PostMapping("/meals/{mealId}/no-show")
	@Operation(summary = "Record a customer no-show", description = "Allowed from the scheduled start time and before service begins. Separate from a voluntary cancellation. Agreed charges must not duplicate existing obligations.")
	@ApiAccess(value = CONSULTANT, rules = "UC-HD-06; BR10")
	public MealCancellationView noShow(@PathVariable UUID mealId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody NoShowInput request) {
		return service.noShow(mealId, idempotencyKey, request);
	}


	@GetMapping("/meals/{mealId}/settlement")
	@Operation(summary = "Get a meal settlement balance", description = "A positive balance requires collection; a negative balance requires a refund. Cancelled meals use their post-cancellation obligations.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-HD-08; BR11")
	public SettlementView settlement(@PathVariable UUID mealId) {
		return service.settlement(mealId);
	}


	@PostMapping("/meals/{mealId}/settlement/closure")
	@Operation(summary = "Close a meal settlement", description = "Requires completed equipment counting and a zero balance. Cancelled meals remain CANCELLED. Contract completion is checked automatically; no endpoint forces its status.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-HD-08; BR01; BR11; BR13")
	public SettlementView close(@PathVariable UUID mealId, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
		return service.close(mealId, idempotencyKey);
	}
}
