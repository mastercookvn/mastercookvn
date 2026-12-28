package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.accounts.AccountDtos.CustomerView;
import org.springframework.format.annotation.DateTimeFormat;
import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

public final class BookingDtos {
	public record OrderFilter(OrderStatus status, @DateTimeFormat(iso = DATE) LocalDate mealFrom,
			@DateTimeFormat(iso = DATE) LocalDate mealTo, String q, UUID customerId) {
	}

	private BookingDtos() {
	}
	public record ServiceSelection(@NotNull UUID serviceId,
			@NotNull @Positive @Digits(integer = 18, fraction = 6) BigDecimal quantity) {
	}
	@Builder(toBuilder = true)
	public record MealInput(
			@Schema(example = "Tiệc gia đình", description = "Free-text event type, not an enum or managed catalog.") @NotBlank String eventType,
			@NotBlank String address, @Schema(example = "2026-12-20T11:00:00+07:00") @NotNull OffsetDateTime startsAt,
			@Schema(example = "2026-12-20T14:00:00+07:00") @NotNull OffsetDateTime endsAt,
			@NotNull @Positive Integer servingTables,
			@Schema(description = "Cannot exceed the number of serving tables.") @NotNull @PositiveOrZero Integer setupTables,
			@NotNull @PositiveOrZero Integer setupChairs,
			@Schema(description = "Choose exactly one: menuSetId or a nonempty dishIds list.") UUID menuSetId,
			List<@NotNull UUID> dishIds, @NotNull List<@NotNull @Valid ServiceSelection> services, String contactName,
			String contactPhone, String notes) {
	}
	public record EstimateInput(@NotEmpty List<@NotNull @Valid MealInput> meals) {
	}
	public record CustomerOrderInput(String notes, @NotEmpty List<@NotNull @Valid MealInput> meals) {
	}
	public record OnBehalfOrderInput(@NotBlank String customerName, @NotBlank String customerPhone,
			@Schema(description = "Confirms an existing profile when the phone matches but the name differs, avoiding a duplicate customer.") UUID confirmedCustomerId,
			String contactAddress, String notes, @NotEmpty List<@NotNull @Valid MealInput> meals) {
	}
	@Builder(toBuilder = true)
	public record PriceBreakdown(BigDecimal dishAmount, BigDecimal serviceAmount, BigDecimal deliveryFee,
			BigDecimal surcharge, String surchargeReason, BigDecimal taxRate, BigDecimal taxAmount,
			BigDecimal roundingDifference, BigDecimal total) {
	}
	public record BookingWarning(String code, Integer mealIndex, UUID mealId, String message) {
	}
	public record MealEstimate(int mealIndex, PriceBreakdown price, boolean deliveryFeePending) {
	}
	@Builder
	public record EstimateView(List<MealEstimate> meals, BigDecimal total, List<BookingWarning> warnings,
			@Schema(description = "Always false. Does not save an order or reserve resources.") boolean binding) {
	}
	public record MealDishView(UUID dishId, String dishNameSnapshot, BigDecimal standardUnitPriceSnapshot) {
	}
	public record MealServiceView(UUID serviceId, String nameSnapshot, String unitSnapshot, BigDecimal quantity,
			BigDecimal unitPriceSnapshot) {
	}
	public record MealSummary(UUID id, UUID orderId, UUID contractId, String eventType, String address,
			OffsetDateTime startsAt, OffsetDateTime endsAt, MealStatus status, int servingTables, int setupTables,
			Map<StaffPosition, Integer> plannedStaffByPosition) {
	}
	@Builder
	public record MealView(UUID id, UUID orderId, String eventType, String address, OffsetDateTime startsAt,
			OffsetDateTime endsAt, OffsetDateTime equipmentStartsAt, OffsetDateTime equipmentEndsAt,
			int originalServingTables, int servingTables, int setupTables, int setupChairs,
			Map<StaffPosition, Integer> plannedStaffByPosition, String contactName, String contactPhone, String notes,
			MealStatus status, UUID statusUpdatedById, OffsetDateTime statusUpdatedAt, List<MealDishView> dishes,
			List<MealServiceView> services, PriceBreakdown price, SurveyView survey,
			List<EquipmentDemandInput> manualEquipment) {
	}
	public record OrderSummary(UUID id, String code, UUID customerId, String customerName, String customerPhone,
			OrderChannel channel, OrderStatus status, OffsetDateTime createdAt, int mealCount,
			OffsetDateTime firstMealAt, BigDecimal total, UUID contractId) {
	}
	@Builder
	public record OrderView(UUID id, String code, CustomerView customer, UUID createdById, OrderChannel channel,
			OrderStatus status, OffsetDateTime createdAt, String notes, String rejectionReason,
			OffsetDateTime temporaryHoldExpiresAt, UUID contractId, List<MealView> meals, BigDecimal total,
			List<BookingWarning> warnings) {
	}
	public record SurveyAnswerInput(@NotNull @PositiveOrZero Integer sortOrder, @NotBlank String question,
			@NotBlank String answer) {
	}
	public record SurveyInput(@NotNull @PositiveOrZero @Digits(integer = 18, fraction = 6) BigDecimal distanceKm,
			String notes, @NotEmpty List<@NotNull @Valid SurveyAnswerInput> answers,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal agreedSurcharge,
			String surchargeReason) {
	}
	@Builder
	public record SurveyView(UUID id, UUID mealId, BigDecimal distanceKm, String notes, List<SurveyAnswerInput> answers,
			BigDecimal deliveryFee,
			@Schema(description = "Agreed site surcharge, excluding automatic holiday surcharges.") BigDecimal agreedSurcharge,
			@Schema(description = "Reason entered for the agreed site surcharge.") String surchargeReason,
			UUID recordedById, OffsetDateTime recordedAt) {
	}
	public record EquipmentDemandInput(@NotNull UUID equipmentTypeId, @NotNull @PositiveOrZero Integer quantity) {
	}
	public record ResourcePlanInput(
			@Schema(description = "The equipment window must cover service times and include the configured cleaning period after return.") @NotNull OffsetDateTime equipmentStartsAt,
			@NotNull OffsetDateTime equipmentEndsAt,
			@NotNull Map<@NotNull StaffPosition, @NotNull @PositiveOrZero Integer> plannedStaffByPosition,
			@NotNull List<@NotNull @Valid EquipmentDemandInput> manualEquipment) {
	}
	@Builder
	public record EquipmentAvailability(UUID equipmentTypeId, String name, int required, int usableOwned,
			int overlappingReserved, int available, int shortage, boolean belowMinimum) {
	}
	@Builder
	public record StaffAvailability(StaffPosition position, int suggested, int planned, int available, int shortage) {
	}
	@Builder
	public record MealAvailability(UUID mealId, boolean sufficient, OffsetDateTime staffStartsAt,
			OffsetDateTime staffEndsAt, List<EquipmentAvailability> equipment, List<StaffAvailability> staff) {
	}
	@Builder
	public record AvailabilityView(UUID orderId, OffsetDateTime checkedAt, boolean sufficient,
			List<MealAvailability> meals, List<BookingWarning> warnings) {
	}
	public record RejectOrder(@NotBlank String reason) {
	}
}
