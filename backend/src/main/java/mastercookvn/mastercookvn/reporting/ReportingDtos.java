package mastercookvn.mastercookvn.reporting;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.format.annotation.DateTimeFormat;
import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

public final class ReportingDtos {
	public record RevenueFilter(@NotNull @DateTimeFormat(iso = DATE) LocalDate from,
			@NotNull @DateTimeFormat(iso = DATE) LocalDate to, @Schema(defaultValue = "MONTH") ReportGrouping groupBy,
			String eventType) {
		public RevenueFilter {
			if (groupBy == null) {
				groupBy = ReportGrouping.MONTH;
			}
		}
	}

	public record EquipmentReportFilter(@NotNull @DateTimeFormat(iso = DATE) LocalDate from,
			@NotNull @DateTimeFormat(iso = DATE) LocalDate to, UUID equipmentTypeId, Boolean belowMinimum) {
	}

	public record ReviewFilter(@NotNull @DateTimeFormat(iso = DATE) LocalDate from,
			@NotNull @DateTimeFormat(iso = DATE) LocalDate to, @Min(1) @Max(5) Integer rating, String eventType) {
	}

	private ReportingDtos() {
	}
	public enum DashboardBlock {
		ORDERS_AWAITING_SURVEY, ORDERS_AWAITING_ACCEPTANCE, CONTRACTS_EXPIRING, CONTRACTS_AWAITING_CONFIRMATION, CONTRACTS_AWAITING_DEPOSIT, PENDING_ADDENDA, MEALS_AWAITING_SETTLEMENT, REFUNDS_DUE, INVENTORY_AWAITING_CLOSE, MEALS_AWAITING_ISSUE, MEALS_AWAITING_COUNT, EQUIPMENT_BELOW_MINIMUM, MEALS_BELOW_SUGGESTED_STAFFING, UNPROCESSED_PRICE_PROPOSALS
	}
	public enum ReportGrouping {
		DAY, MONTH
	}
	public record DashboardCount(DashboardBlock block, long count) {
	}
	@Builder
	public record DashboardView(LocalDate from, LocalDate to, OffsetDateTime generatedAt, List<DashboardCount> counts) {
	}
	@Builder
	public record DashboardItem(UUID id, String code, UUID orderId, UUID mealId, UUID contractId, String label,
			OffsetDateTime dueAt) {
	}
	@Builder
	public record RevenueTotals(BigDecimal dishRevenue, BigDecimal serviceRevenue, BigDecimal deliveryRevenue,
			BigDecimal surchargeRevenue, BigDecimal tax, BigDecimal compensation, BigDecimal payments,
			BigDecimal refunds, BigDecimal retainedCancellationMoney) {
	}
	public record RevenueRow(LocalDate periodStartsOn, RevenueTotals totals) {
	}
	public record RevenueReportView(RevenueTotals totals, PageResponse<RevenueRow> rows) {
	}
	@Builder
	public record FoodCostRow(@Schema(type = "string", example = "2026-11") YearMonth month,
			InventoryPeriodStatus status, BigDecimal dishRevenue, BigDecimal consumptionCost,
			@Schema(description = "Null when the period is not closed or food revenue is zero.") BigDecimal actualFoodCost,
			BigDecimal targetFoodCost, BigDecimal ingredientProfit) {
	}
	@Builder
	public record BookingStatisticsView(Map<OrderStatus, Long> ordersByStatus, Map<MealStatus, Long> mealsByStatus,
			long cancelledMealCount, long mealCount,
			@Schema(description = "Cancelled meals divided by all meals in the service-date range. Null when there are no meals.") BigDecimal mealCancellationRate,
			long reviewCount, BigDecimal averageRating, Map<Integer, Long> ratingDistribution) {
	}
	@Builder
	public record EquipmentReportRow(UUID equipmentTypeId, String name, String unit, int ownedQuantity,
			int readyQuantity, int inUseQuantity, int damagedQuantity, int minimumQuantity, boolean belowMinimum,
			long purchased, long damagedDuringPeriod, long lost, long restored, long disposed,
			BigDecimal compensation) {
	}
	public record ReviewInput(@NotNull @Min(1) @Max(5) Integer rating, String comment) {
	}
	public record ReviewView(UUID id, UUID mealId, UUID customerId, int rating, String comment, UUID enteredById,
			OffsetDateTime enteredAt) {
	}
}
