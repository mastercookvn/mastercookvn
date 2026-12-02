package mastercookvn.mastercookvn.equipment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;

public final class EquipmentDtos {
	private EquipmentDtos() {
	}
	public record EquipmentTypeInput(@NotBlank String name, @NotBlank String unit, @NotNull EquipmentBasis basis,
			@Schema(description = "Required unless the basis is MANUAL.") @PositiveOrZero BigDecimal rate,
			@Schema(description = "Null uses the configured default reserve rate; zero means no reserve.") @PositiveOrZero BigDecimal reserveRate,
			@NotNull @PositiveOrZero Integer minimumQuantity,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal compensationUnitPrice,
			@NotNull Boolean active) {
	}
	public record EquipmentTypeView(UUID id, String name, String unit, EquipmentBasis basis, BigDecimal rate,
			BigDecimal reserveRate, int minimumQuantity, BigDecimal compensationUnitPrice, boolean active) {
	}
	public record EquipmentStockView(UUID equipmentTypeId, String name, String unit, int ownedQuantity,
			int readyQuantity, int inUseQuantity, int damagedQuantity, int minimumQuantity, boolean belowMinimum) {
	}
	public record EquipmentPurchaseLineInput(@NotNull UUID equipmentTypeId, @NotNull @Positive Integer quantity,
			@NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal unitPrice) {
	}
	public record EquipmentPurchaseInput(@NotNull OffsetDateTime enteredAt, @NotBlank String supplierName,
			String supplierPhone, String notes, @NotEmpty List<@NotNull @Valid EquipmentPurchaseLineInput> lines) {
	}
	public record EquipmentPurchaseLineView(UUID equipmentTypeId, String nameSnapshot, String unitSnapshot,
			int quantity, BigDecimal unitPrice, BigDecimal amount) {
	}
	public record EquipmentPurchaseView(UUID id, String code, OffsetDateTime enteredAt, String supplierName,
			String supplierPhone, String notes, UUID enteredById, List<EquipmentPurchaseLineView> lines,
			BigDecimal total) {
	}
	public record IssueLineInput(@NotNull UUID equipmentTypeId, @NotNull @Positive Integer quantity) {
	}
	public record IssueInput(@NotEmpty List<@NotNull @Valid IssueLineInput> lines) {
	}
	public record IssueLineView(UUID id, UUID equipmentTypeId, String nameSnapshot, String unitSnapshot,
			int plannedQuantity, int quantity,
			@Schema(description = "Compensation unit price captured in the issued contract, not the current equipment catalog price. Available before the first return count.") BigDecimal compensationUnitPriceSnapshot) {
	}
	public record IssueView(UUID id, UUID mealId, EquipmentIssueStatus status, OffsetDateTime issuedAt, UUID issuedById,
			List<IssueLineView> lines, UUID countReportId) {
	}
	public record CountLineInput(@NotNull UUID issueLineId, @NotNull @PositiveOrZero Integer returnedGood,
			@NotNull @PositiveOrZero Integer damaged, @NotNull @PositiveOrZero Integer lost,
			@NotNull @PositiveOrZero Integer customerLiableQuantity, String reason) {
	}
	public record CountInput(@NotNull OffsetDateTime countedAt,
			@Schema(description = "false saves a draft; true confirms all lines. Only confirmation moves stock.") @NotNull Boolean confirm,
			@NotEmpty List<@NotNull @Valid CountLineInput> lines) {
	}
	public record CountLineView(UUID issueLineId, int returnedGood, int damaged, int lost, int customerLiableQuantity,
			BigDecimal compensationUnitPriceSnapshot, BigDecimal compensationAmount, String reason) {
	}
	public record CountView(UUID id, UUID issueId, boolean confirmed, OffsetDateTime countedAt, UUID countedById,
			List<CountLineView> lines, BigDecimal totalCompensation) {
	}
	public record DamageHandlingInput(@NotNull EquipmentDamageAction action, @NotNull @Positive Integer quantity,
			@NotBlank String reason, @NotNull OffsetDateTime occurredAt) {
	}
	public record DamageHandlingView(UUID id, UUID equipmentTypeId, EquipmentDamageAction action, int quantity,
			String reason, OffsetDateTime occurredAt, UUID recordedById) {
	}
}
