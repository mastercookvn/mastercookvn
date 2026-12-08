package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;

public final class InventoryDtos {
	private InventoryDtos() {
	}
	public record IngredientPurchaseLineInput(@NotNull UUID ingredientId,
			@Schema(description = "Must match the ingredient's standard unit. No automatic unit conversion.") @NotBlank String standardUnit,
			@NotNull @Positive BigDecimal quantity,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal unitPrice) {
	}
	public record IngredientPurchaseInput(@NotNull OffsetDateTime enteredAt, @NotBlank String supplierName,
			String supplierPhone, String notes, @NotEmpty List<@NotNull @Valid IngredientPurchaseLineInput> lines) {
	}
	public record IngredientPurchaseLineView(UUID ingredientId, String ingredientName, String unitSnapshot,
			BigDecimal quantity, BigDecimal unitPrice, BigDecimal amount, boolean differsFromCurrentPrice) {
	}
	public record IngredientPurchaseView(UUID id, String code, OffsetDateTime enteredAt, String supplierName,
			String supplierPhone, String notes, UUID enteredById, List<IngredientPurchaseLineView> lines,
			BigDecimal totalAmount) {
	}
	public record OpeningInventoryLine(@NotNull UUID ingredientId, @NotNull @PositiveOrZero BigDecimal quantity,
			@NotNull @PositiveOrZero BigDecimal unitPrice) {
	}
	public record OpeningInventoryInput(@NotEmpty List<@NotNull @Valid OpeningInventoryLine> lines) {
	}
	public record InventoryCountLine(@NotNull UUID ingredientId,
			@NotNull @PositiveOrZero BigDecimal actualClosingQuantity, String notes) {
	}
	public record InventoryCountInput(
			@Schema(description = "false saves a draft; true requires counts for all ingredients before awaiting closure.") @NotNull Boolean submit,
			@NotEmpty List<@NotNull @Valid InventoryCountLine> lines) {
	}
	public record InventoryLineView(UUID ingredientId, String ingredientName, String standardUnit,
			BigDecimal openingQuantity, BigDecimal openingValue, BigDecimal purchasedQuantity,
			BigDecimal purchasedValue, @Schema(description = "Null until counted.") BigDecimal actualClosingQuantity,
			BigDecimal averageUnitPrice, BigDecimal closingValue, BigDecimal consumptionCost, String notes) {
	}
	public record InventoryPeriodView(UUID id, @Schema(type = "string", example = "2026-11") YearMonth month,
			@Schema(description = "Null during draft counting; the domain model does not define a DRAFT status.") InventoryPeriodStatus status,
			boolean countComplete, BigDecimal dishRevenue, BigDecimal consumptionCost,
			@Schema(description = "Null when the period is not closed or food revenue is zero.") BigDecimal actualFoodCost,
			BigDecimal ingredientProfit, UUID countedById, OffsetDateTime countedAt, UUID closedById,
			OffsetDateTime closedAt) {
	}
	public record PeriodReopenInput(@NotBlank String reason) {
	}
	public record PeriodReopenView(YearMonth reopenedMonth, List<YearMonth> invalidatedLaterMonths) {
	}
	public record TargetFoodCostSuggestionView(@Schema(type = "string", example = "2026-11") YearMonth sourceMonth,
			@Schema(type = "string", example = "2026-12", description = "Month after the source period. Informational only; not a scheduled settings change.") YearMonth suggestedForMonth,
			InventoryPeriodStatus sourcePeriodStatus, BigDecimal currentTargetFoodCost,
			@Schema(description = "Positive actual food cost of the closed source period. Null when the period is not closed, food revenue is zero, or actual food cost is not positive. Never substitutes zero for an unavailable suggestion.") BigDecimal suggestedTargetFoodCost) {
	}
	public record PriceProposalBatchView(UUID id, @Schema(type = "string", example = "2026-12") YearMonth month,
			OffsetDateTime calculationAt, OffsetDateTime fromDate, OffsetDateTime toDate, OffsetDateTime createdAt,
			int totalLines, int processedLines) {
	}
	public record PriceProposalLineView(UUID id, UUID ingredientId, String ingredientName, String standardUnit,
			BigDecimal previousPrice, BigDecimal proposedPrice, BigDecimal selectedPrice,
			@Schema(description = "Null until a decision is recorded.") PriceDecision decision, UUID processedById,
			OffsetDateTime processedAt) {
	}
	public record PriceDecisionInput(@NotNull PriceDecision decision,
			@Schema(description = "Required for ADJUSTED. ACCEPTED uses proposedPrice; SKIPPED leaves the price unchanged.") @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal selectedPrice) {
	}
}
