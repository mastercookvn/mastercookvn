package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.format.annotation.DateTimeFormat;
import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

public final class PaymentDtos {
	public record PaymentFilter(UUID contractId, TransactionKind kind, PaymentStatus status, LocalDate from,
			LocalDate to) {
	}

	public record TransactionQuery(TransactionKind type, PaymentStatus status,
			@DateTimeFormat(iso = DATE) LocalDate from, @DateTimeFormat(iso = DATE) LocalDate to) {
	}

	private PaymentDtos() {
	}
	public record AllocationInput(@NotNull UUID mealId,
			@NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal amount) {
	}
	public record AllocationView(UUID mealId, BigDecimal amount, BigDecimal requiredDepositPortion,
			BigDecimal prepaymentPortion) {
	}
	public record ManualPaymentInput(@NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal amount,
			@NotNull ManualPaymentMethod method, @NotNull OffsetDateTime occurredAt, @NotBlank String referenceCode,
			UUID evidenceAttachmentId,
			@Schema(description = "Allocations must sum to amount. The server classifies deposit and prepayment portions.") @NotEmpty List<@NotNull @Valid AllocationInput> allocations) {
	}
	public record RefundInput(@NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal amount,
			@NotNull ManualPaymentMethod method, @NotNull OffsetDateTime occurredAt, @NotBlank String referenceCode,
			@NotNull UUID evidenceAttachmentId, @NotEmpty List<@NotNull @Valid AllocationInput> allocations) {
	}
	public record OnlinePaymentInput(
			@Schema(description = "Requested payment amount. The server checks configured deposit bounds and current obligations.") @NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal amount,
			@Schema(description = "Omit for server allocation by meal value; otherwise targets a meal belonging to the contract.") UUID mealId,
			@Schema(description = "Set when paying the extra deposit for an addendum belonging to the contract.") UUID addendumId) {
	}
	public record PaymentView(UUID id, UUID contractId, TransactionKind type, PaymentMethod method, BigDecimal amount,
			PaymentStatus status, String referenceCode, OffsetDateTime occurredAt, UUID recordedById,
			UUID evidenceAttachmentId, List<AllocationView> allocations) {
	}
	@lombok.Builder(toBuilder = true)
	public record OnlinePaymentView(UUID requestId, UUID transactionId, UUID contractId, BigDecimal amount,
			PaymentStatus status, String providerReference, String qrPayload, OffsetDateTime expiresAt,
			SePayGatewayDtos.CheckoutForm checkout) {
	}
	@Schema(description = "Native SePay bank-transfer webhook. Authentication uses the configured API key, never a customer-supplied success flag.")
	public record PaymentNotification(@NotNull @Positive Long id, String gateway, @NotBlank String transactionDate,
			@NotBlank String accountNumber, String code, String content, @NotBlank String transferType,
			@NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal transferAmount, String referenceCode,
			BigDecimal accumulated, String subAccount, String description) {
	}
	public record PaymentAcknowledgement(boolean success) {
	}
	public record RefundDueView(UUID contractId, UUID mealId, String customerName, String customerPhone,
			BigDecimal outstandingRefund, String reason) {
	}
}
