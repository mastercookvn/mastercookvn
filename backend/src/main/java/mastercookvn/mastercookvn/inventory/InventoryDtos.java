package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.format.annotation.DateTimeFormat;

public final class InventoryDtos {
	private InventoryDtos() {
	}
	public record PurchaseFilter(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, String q, UUID ingredientId) {
	}
	public record IngredientPurchaseLineInput(@NotNull UUID ingredientId,
			@Schema(description = "Must match the ingredient's standard unit. No automatic unit conversion.") @NotBlank String standardUnit,
			@NotNull @Positive @Digits(integer = 18, fraction = 6) BigDecimal quantity,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal unitPrice) {
	}
	public record IngredientPurchaseInput(@NotNull OffsetDateTime enteredAt,
			@Schema(description = "Use the market name for market purchases; the phone may then be empty.") @NotBlank @Size(max = 200) String supplierName,
			@Size(max = 30) String supplierPhone, @Size(max = 2000) String notes,
			@NotEmpty @Size(max = 200) List<@NotNull @Valid IngredientPurchaseLineInput> lines) {
	}
	public record IngredientPurchaseLineView(UUID ingredientId, String ingredientName, String unitSnapshot,
			BigDecimal quantity, BigDecimal unitPrice, BigDecimal amount, boolean differsFromCurrentPrice) {
	}
	public record IngredientPurchaseView(UUID id,
			@Schema(example = "PN-202611-0001", description = "Generated from the purchase month and a sequence.") String code,
			OffsetDateTime enteredAt, String supplierName, String supplierPhone, String notes, UUID enteredById,
			UUID updatedById, OffsetDateTime updatedAt, List<IngredientPurchaseLineView> lines,
			@Schema(description = "Sum of line amounts; each line amount is quantity times unit price rounded to whole VND.") BigDecimal totalAmount) {
	}
	public record OpeningInventoryLine(@NotNull UUID ingredientId,
			@NotNull @PositiveOrZero @Digits(integer = 18, fraction = 6) BigDecimal quantity,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal unitPrice) {
	}
	public record OpeningInventoryInput(@NotEmpty @Size(max = 1000) List<@NotNull @Valid OpeningInventoryLine> lines) {
	}
	public record InventoryCountLine(@NotNull UUID ingredientId,
			@NotNull @PositiveOrZero @Digits(integer = 18, fraction = 6) BigDecimal actualClosingQuantity,
			@Size(max = 2000) String notes) {
	}
	public record InventoryCountInput(
			@Schema(description = "false saves a draft; true requires counts for all ingredients before awaiting closure.") @NotNull Boolean submit,
			@NotNull @Size(max = 1000) List<@NotNull @Valid InventoryCountLine> lines) {
	}
	public record InventoryLineView(UUID ingredientId, String ingredientName, String standardUnit,
			@Schema(description = "Null while the previous month is not closed.") BigDecimal openingQuantity,
			@Schema(description = "Null while the previous month is not closed.") BigDecimal openingValue,
			BigDecimal purchasedQuantity, BigDecimal purchasedValue,
			@Schema(description = "Null until counted.") BigDecimal actualClosingQuantity,
			@Schema(description = "Null until the period is closed.") BigDecimal averageUnitPrice,
			@Schema(description = "Null until the period is closed.") BigDecimal closingValue,
			@Schema(description = "Null until the period is closed.") BigDecimal consumptionCost, String notes) {
	}
	public record InventoryPeriodView(UUID id, @Schema(type = "string", example = "2026-11") YearMonth month,
			@Schema(description = "Null during draft counting; the domain model does not define a DRAFT status.") InventoryPeriodStatus status,
			@Schema(description = "True once the count has been submitted and the period awaits closure or is closed.") boolean countComplete,
			BigDecimal dishRevenue, BigDecimal consumptionCost,
			@Schema(description = "Null when the period is not closed or food revenue is zero.") BigDecimal actualFoodCost,
			BigDecimal ingredientProfit, UUID countedById, OffsetDateTime countedAt, UUID closedById,
			OffsetDateTime closedAt) {
	}
	public record PeriodReopenInput(@NotBlank @Size(max = 2000) String reason) {
	}
	public record CountReturnInput(@NotBlank @Size(max = 2000) String reason) {
	}
	public record PeriodReopenView(@Schema(type = "string", example = "2026-11") YearMonth reopenedMonth,
			@Schema(description = "Later periods that returned to draft because their opening stock depends on the reopened period.") List<YearMonth> invalidatedLaterMonths) {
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
