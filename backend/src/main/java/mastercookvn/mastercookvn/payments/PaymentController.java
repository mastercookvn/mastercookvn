package mastercookvn.mastercookvn.payments;

import java.time.LocalDate;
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
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "06. Payments")
public class PaymentController {
	private final PaymentService service;

	public PaymentController(PaymentService service) {
		this.service = service;
	}


	@GetMapping("/contracts/{contractId}/transactions")
	@Operation(summary = "List payments and refunds", description = "Sort fields: occurredAt (default: descending), amount. from and to are inclusive dates in Vietnam time.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-DT-06; BR01; BR11")
	public PageResponse<PaymentView> transactions(@PathVariable UUID contractId,
			@RequestParam(required = false) TransactionKind type, @RequestParam(required = false) PaymentStatus status,
			@RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
			@Valid @ParameterObject PageQuery page) {
		return service.transactions(contractId, type, status, from, to, page);
	}


	@PostMapping("/contracts/{contractId}/online-payment-requests")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create an online payment request", description = "Expired QR codes require a new request. Customers cannot mark a payment as successful. Creating a QR code does not extend the resource hold deadline.")
	@ApiAccess(value = CUSTOMER, owner = true, rules = "UC-HD-03; BR01; BR08; BR11; TS02; TS03; TS07")
	public OnlinePaymentView online(@PathVariable UUID contractId,
			@RequestHeader("Idempotency-Key") UUID idempotencyKey, @Valid @RequestBody OnlinePaymentInput request) {
		return service.online(contractId, idempotencyKey, request);
	}


	@GetMapping("/online-payment-requests/{requestId}")
	@Operation(summary = "Get an online payment request status")
	@ApiAccess(value = {CUSTOMER, ACCOUNTANT}, owner = true, rules = "UC-HD-03; BR08")
	public OnlinePaymentView onlineStatus(@PathVariable UUID requestId) {
		return service.onlineStatus(requestId);
	}


	@PostMapping("/payment-notifications")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Receive a payment provider callback (DRAFT)", description = "No provider has been selected. The payload and signature header are proposals, not an implemented integration. Requires raw-body signature, source, reference, and amount verification plus replay protection; does not use a customer session. Provider transaction IDs must be unique; duplicate notifications return 204 without double counting. Late payments are recorded with a refund obligation and do not restore expired holds.")
	@ApiAccess(rules = "UC-HD-03; BR08")
	public void notification(@RequestHeader("X-Payment-Signature") String signature,
			@Valid @RequestBody PaymentNotification request) {
		service.notification(signature, request);
	}


	@PostMapping("/contracts/{contractId}/manual-payments")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Record a manual payment", description = "For actual cash or bank transfers outside the QR flow. Clients cannot assign SUCCEEDED or ONLINE. Retries must not record money twice.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-HD-04; BR01; BR08; BR11")
	public PaymentView manual(@PathVariable UUID contractId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody ManualPaymentInput request) {
		return service.manual(contractId, idempotencyKey, request);
	}


	@PostMapping("/contracts/{contractId}/refunds")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Record a completed refund", description = "Evidence is required. The refund cannot exceed the outstanding obligation. Payments and refunds are separate records.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-HD-07; BR10; BR11")
	public PaymentView refund(@PathVariable UUID contractId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody RefundInput request) {
		return service.refund(contractId, idempotencyKey, request);
	}


	@GetMapping("/refund-obligations")
	@Operation(summary = "List outstanding refund obligations", description = "Sort fields: contractId (default: ascending), outstandingRefund. Only includes positive outstanding refunds.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-HD-07; UC-BC-01; BR10; BR11")
	public PageResponse<RefundDueView> refundDue(@RequestParam(required = false) UUID contractId,
			@Valid @ParameterObject PageQuery page) {
		return service.refundDue(contractId, page);
	}
}
