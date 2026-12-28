package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;

public interface EquipmentOperations {
	PageResponse<EquipmentTypeView> types(String q, Boolean active, PageQuery page);


	EquipmentTypeView createType(EquipmentTypeInput request);


	EquipmentTypeView updateType(UUID equipmentTypeId, EquipmentTypeInput request);


	PageResponse<EquipmentStockView> stock(String q, Boolean belowMinimum, PageQuery page);


	PageResponse<EquipmentPurchaseView> purchases(LocalDate from, LocalDate to, UUID equipmentTypeId, PageQuery page);


	EquipmentPurchaseView purchase(UUID idempotencyKey, EquipmentPurchaseInput request);


	EquipmentPurchaseView purchaseDetail(UUID purchaseId);


	PageResponse<IssueView> issues(LocalDate from, LocalDate to, EquipmentIssueStatus status, PageQuery page);


	IssueView draft(UUID mealId, IssueInput request);


	IssueView issueDetail(UUID mealId);


	Map<UUID, Integer> issuePlan(UUID mealId);


	IssueView cancelDraft(UUID issueId, UUID idempotencyKey);


	IssueView issue(UUID issueId, UUID idempotencyKey);


	CountView count(UUID issueId, UUID idempotencyKey, CountInput request);


	CountView countDetail(UUID issueId);


	DamageHandlingView handleDamage(UUID equipmentTypeId, UUID idempotencyKey, DamageHandlingInput request);


	PageResponse<DamageHandlingView> damageHistory(UUID equipmentTypeId, PageQuery page);
}
