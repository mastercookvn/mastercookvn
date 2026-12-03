package mastercookvn.mastercookvn.api;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;

public final class ApiTypes {
	private ApiTypes() {
	}

	@Schema(enumAsRef = true)
	public enum Role {
		CUSTOMER, BRANCH_MANAGER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER
	}
	@Schema(enumAsRef = true)
	public enum OrderStatus {
		PENDING, ACCEPTED, REJECTED, EXPIRED, CANCELLED
	}
	@Schema(enumAsRef = true)
	public enum OrderChannel {
		ONLINE, ON_BEHALF
	}
	@Schema(enumAsRef = true)
	public enum ContractStatus {
		AWAITING_CONFIRMATION_AND_DEPOSIT, ACTIVE, EXPIRED, CANCELLED, COMPLETED
	}
	@Schema(enumAsRef = true)
	public enum MealStatus {
		PLANNED, CONFIRMED, PREPARING, SERVING, AWAITING_COUNT, AWAITING_SETTLEMENT, COMPLETED, CANCELLED
	}
	@Schema(enumAsRef = true)
	public enum AddendumStatus {
		PENDING, AWAITING_EXTRA_DEPOSIT, APPLIED, CANCELLED
	}
	@Schema(enumAsRef = true)
	public enum PaymentStatus {
		PENDING, SUCCEEDED, FAILED
	}
	@Schema(enumAsRef = true)
	public enum PaymentMethod {
		CASH, BANK_TRANSFER, ONLINE
	}
	@Schema(enumAsRef = true)
	public enum ManualPaymentMethod {
		CASH, BANK_TRANSFER
	}
	@Schema(enumAsRef = true)
	public enum TransactionKind {
		PAYMENT, REFUND
	}
	@Schema(enumAsRef = true)
	public enum ConfirmationMethod {
		PAPER, ONLINE
	}
	@Schema(enumAsRef = true)
	public enum StaffPosition {
		SERVER, COOK, DRIVER, COUNTER
	}
	@Schema(enumAsRef = true)
	public enum StaffType {
		PERMANENT, TEMPORARY
	}
	@Schema(enumAsRef = true)
	public enum EquipmentBasis {
		PERSON, SETUP_TABLE, MEAL, MANUAL
	}
	@Schema(enumAsRef = true)
	public enum EquipmentIssueStatus {
		DRAFT, ISSUED, COUNTED, CANCELLED
	}
	@Schema(enumAsRef = true)
	public enum InventoryPeriodStatus {
		AWAITING_CLOSE, CLOSED
	}
	@Schema(enumAsRef = true)
	public enum EquipmentDamageAction {
		RESTORE, DISPOSE
	}
	@Schema(enumAsRef = true)
	public enum PriceDecision {
		ACCEPTED, ADJUSTED, SKIPPED
	}
	@Schema(enumAsRef = true)
	public enum MealProgress {
		START_PREPARATION, START_SERVICE, FINISH_SERVICE
	}

	@ParameterObject
	public record PageQuery(@Schema(description = "Zero-based page index.", defaultValue = "0") @Min(0) Integer page,
			@Schema(description = "Items per page. Proposed API limit, not a business setting.", defaultValue = "20") @Min(1) @Max(100) Integer size,
			@Schema(description = "One sort field: field,asc|desc. Allowed fields are listed per endpoint; the server adds id as a stable tie-breaker.") String sort) {
	}

	public record PageResponse<T>(List<T> items, @Schema(example = "0") int page, @Schema(example = "20") int size,
			long totalElements, int totalPages, boolean hasNext) {
	}

	public record Violation(String field, String message) {
	}

	@Schema(name = "ApiProblem", description = "RFC 9457. errors is only present for invalid input.")
	public record ApiProblem(@Schema(example = "about:blank") String type, String title,
			@Schema(example = "400") int status, String detail, @Schema(example = "/api/v1/orders") String instance,
			List<Violation> errors,
			@Schema(description = "Machine-readable application or HTTP error code, when available.") String code,
			@Schema(description = "Reference for server-side diagnostics; present for unexpected server failures.") String errorId) {
	}
}
