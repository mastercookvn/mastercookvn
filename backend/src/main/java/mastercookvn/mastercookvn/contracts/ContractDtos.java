package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.booking.BookingDtos.MealDishView;
import mastercookvn.mastercookvn.booking.BookingDtos.MealServiceView;
import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;

public final class ContractDtos {
	private ContractDtos() {
	}
	public record AgreedSurcharge(@NotNull UUID mealId,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal amount, String reason) {
	}
	public record IssueContractInput(@NotBlank String terms,
			@NotNull List<@NotNull @Valid AgreedSurcharge> surcharges) {
	}
	public record ConfirmationView(UUID id, ConfirmationMethod method, UUID confirmedById, String signerName,
			OffsetDateTime signedAt, UUID recordedById, UUID signedAttachmentId) {
	}
	public record OnlineConfirmation(
			@Schema(description = "Must be true. The server derives the signer and timestamp from the session and server clock.") @NotNull @AssertTrue Boolean accepted,
			@Schema(description = "Version or hash of the content reviewed. A mismatch with the current version returns 409.") @NotBlank String contentVersion) {
	}
	public record PaperConfirmation(@NotBlank String signerName, @NotNull OffsetDateTime signedAt,
			@NotNull UUID signedAttachmentId, @NotBlank String contentVersion) {
	}
	public record CompensationSnapshot(UUID equipmentTypeId, String nameSnapshot, BigDecimal unitPriceSnapshot) {
	}
	public record ContractMealSnapshot(UUID mealId, String eventType, String address, OffsetDateTime startsAt,
			OffsetDateTime endsAt, int servingTables, int setupTables, int setupChairs, List<MealDishView> dishes,
			List<MealServiceView> services, PriceBreakdown price, List<CompensationSnapshot> compensationPrices) {
	}
	public record ContractSummary(UUID id, String number, UUID orderId, UUID customerId, ContractStatus status,
			BigDecimal totalValue, BigDecimal requiredDeposit, BigDecimal paid, BigDecimal refunded, BigDecimal balance,
			OffsetDateTime depositDeadline) {
	}
	@Builder(toBuilder = true)
	public record ContractView(UUID id, String number, UUID orderId, UUID customerId, ContractStatus status,
			String contentVersion, String termsSnapshot, List<ContractMealSnapshot> issuedMeals,
			BigDecimal originalTotalValue, BigDecimal currentTotalValue, BigDecimal requiredDeposit,
			OffsetDateTime issuedAt, OffsetDateTime quotationValidUntil, OffsetDateTime depositDeadline,
			ConfirmationView confirmation, BigDecimal paid, BigDecimal refunded, BigDecimal balance,
			@Schema(description = "Customer address recorded at issuance.") String customerAddress,
			@Schema(description = "Business settings in force at issuance.") BusinessSettingsInput policySnapshot) {
	}
	public record DishReplacement(@NotNull UUID originalDishId, @NotNull UUID replacementDishId,
			@Schema(description = "New agreed price, entered only by a consultant. Unchanged dish prices are not supplied by the client.") @NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal agreedStandardPrice) {
	}
	public record AddendumInput(@Positive Integer servingTables,
			@NotNull List<@NotNull @Valid DishReplacement> dishReplacements, @NotBlank String reason) {
	}
	public record AddendumMealContent(int servingTables,
			List<mastercookvn.mastercookvn.booking.BookingDtos.MealDishView> dishes, PriceBreakdown price) {
	}
	@Builder(toBuilder = true)
	public record AddendumView(UUID id, UUID contractId, UUID mealId, String number, String contentVersion,
			AddendumStatus status, AddendumMealContent before, AddendumMealContent after, BigDecimal difference,
			BigDecimal extraDeposit, UUID createdById, OffsetDateTime createdAt, ConfirmationView confirmation,
			String applicationIssue) {
	}
	public record CancellationInput(
			@Schema(description = "Unserved meals belonging to the same order. Select all meals to withdraw an entire pending order, even without a contract. For a contracted order, select individual meals or all remaining unserved meals. Service must not have begun.") @NotEmpty List<@NotNull UUID> mealIds,
			@NotBlank String reason) {
	}
	@Builder
	public record MealCancellationView(UUID mealId, BigDecimal hoursRemaining, BigDecimal refundBasisDeposit,
			BigDecimal excessPrepayment, BigDecimal refundRate, BigDecimal processingFee, BigDecimal refundAmount,
			BigDecimal retainedAmount, BigDecimal agreedAdditionalCharge, String agreementNotes) {
	}
	@Builder(toBuilder = true)
	public record CancellationView(UUID id, UUID orderId, OffsetDateTime requestedAt, UUID recordedById, String reason,
			boolean confirmed, List<MealCancellationView> meals, BigDecimal totalRefund, BigDecimal totalRetained,
			OffsetDateTime expiresAt, String contentVersion) {
	}
	public record NoShowInput(@NotBlank String reason,
			@Schema(description = "Charge agreed outside the system. Must not duplicate food charges already included in the retained obligation.") @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal agreedAdditionalCharge,
			String agreementNotes) {
	}
	@Builder(toBuilder = true)
	public record SettlementView(UUID mealId, BigDecimal currentValue, BigDecimal compensation,
			BigDecimal postCancellationObligation, BigDecimal totalPayable, BigDecimal payments, BigDecimal refunds,
			BigDecimal balance, boolean equipmentCountComplete, boolean closed, UUID closedById,
			OffsetDateTime closedAt) {
	}
}
