package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;

public final class SettingsDtos {
	private SettingsDtos() {
	}
	public record RefundTier(@NotNull @PositiveOrZero Integer minimumDays,
			@NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal refundRate) {
	}
	@Builder(toBuilder = true)
	public record BusinessSettingsInput(
			@Schema(example = "0.35", description = "Positive target food cost ratio. Never automatically overwritten by actual food cost.") @NotNull @Positive BigDecimal targetFoodCost,
			@NotNull @PositiveOrZero BigDecimal taxRate, @NotNull @Positive Integer recommendedDishCount,
			@NotNull @DecimalMin("0.5") @DecimalMax("1") BigDecimal minimumDepositRate,
			@NotNull @DecimalMin("0.5") @DecimalMax("1") BigDecimal maximumDepositRate,
			@NotNull @PositiveOrZero BigDecimal defaultEquipmentReserveRate,
			@NotNull @Positive Integer quotationValidityDays, @NotNull @Positive Integer temporaryHoldHours,
			@NotNull @Positive Integer qrValidityMinutes, @NotNull @PositiveOrZero Integer minimumAdvanceBookingDays,
			@NotNull @Positive Integer maximumAdvanceBookingDays, @NotNull @Positive Integer minimumServingTables,
			@NotNull @PositiveOrZero Integer dishChangeDeadlineDays,
			@NotNull @PositiveOrZero Integer tableChangeDeadlineDays,
			@NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal maximumTableReductionRate,
			@NotEmpty List<@NotNull @Valid RefundTier> depositRefundTiers,
			@NotNull @PositiveOrZero BigDecimal freeDeliveryRadiusKm,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal deliveryFeePerKm,
			@Schema(description = "Display-only reference radius. Never used to validate distance.") @NotNull @PositiveOrZero BigDecimal referenceRadiusKm,
			@NotNull @PositiveOrZero Integer staffArrivalBeforeHours,
			@NotNull @PositiveOrZero Integer equipmentCleaningBufferHours,
			@NotNull @Positive Integer maximumWorkingHoursPerDay,
			@NotNull @PositiveOrZero Integer minimumRestHoursBetweenShifts,
			@NotNull @Positive Integer setupTablesPerServer, @NotNull @Positive Integer servingTablesPerCook,
			@NotNull @Positive Integer minimumCooks, @NotNull @PositiveOrZero Integer driversPerTenTables,
			@NotNull @PositiveOrZero BigDecimal compensationExemptLossRate,
			@NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal moneyRoundingUnit,
			@NotNull @Positive Integer maximumFailedLoginAttempts,
			@Schema(description = "Nonnegative ordinary holiday surcharge on the before-tax food subtotal. The holiday date list is fixed.") @NotNull @PositiveOrZero BigDecimal holidaySurchargeRate,
			@Schema(description = "Nonnegative Tet surcharge on the before-tax food subtotal. Only the highest matching holiday rate applies.") @NotNull @PositiveOrZero BigDecimal tetSurchargeRate) {
	}
	public record BusinessSettingsView(BusinessSettingsInput values, OffsetDateTime effectiveAt, UUID updatedById) {
	}
	@Builder
	public record TargetFoodCostAcceptanceView(UUID id, YearMonth sourceMonth, BigDecimal targetFoodCost,
			OffsetDateTime effectiveAt, UUID acceptedById, UUID sourceCloseKey, boolean sourceOutdated) {
	}
	public record BookingPolicyView(int standardSeatsPerTable, int recommendedDishCount, int minimumAdvanceBookingDays,
			int maximumAdvanceBookingDays, int minimumServingTables, BigDecimal minimumDepositRate,
			BigDecimal maximumDepositRate, List<RefundTier> depositRefundTiers, int dishChangeDeadlineDays,
			int tableChangeDeadlineDays, BigDecimal maximumTableReductionRate, BigDecimal taxRate,
			BigDecimal moneyRoundingUnit, BigDecimal freeDeliveryRadiusKm, BigDecimal deliveryFeePerKm,
			BigDecimal referenceRadiusKm, int temporaryHoldHours, int quotationValidityDays,
			BigDecimal holidaySurchargeRate, BigDecimal tetSurchargeRate) {
	}
	public record OperationalPolicyView(int staffArrivalBeforeHours, int maximumWorkingHoursPerDay,
			int minimumRestHoursBetweenShifts, int setupTablesPerServer, int servingTablesPerCook, int minimumCooks,
			int driversPerTenTables, BigDecimal compensationExemptLossRate) {
	}
}
