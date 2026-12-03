package mastercookvn.mastercookvn.equipment;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

@Service
public class EquipmentService {
	public PageResponse<EquipmentTypeView> types(String q, Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	public EquipmentTypeView createType(EquipmentTypeInput request) {
		throw new NotImplementedException();
	}


	public EquipmentTypeView updateType(UUID equipmentTypeId, EquipmentTypeInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<EquipmentStockView> stock(String q, Boolean belowMinimum, PageQuery page) {
		throw new NotImplementedException();
	}


	public PageResponse<EquipmentPurchaseView> purchases(LocalDate from, LocalDate to, UUID equipmentTypeId,
			PageQuery page) {
		throw new NotImplementedException();
	}


	public EquipmentPurchaseView purchase(UUID idempotencyKey, EquipmentPurchaseInput request) {
		throw new NotImplementedException();
	}


	public EquipmentPurchaseView purchaseDetail(UUID purchaseId) {
		throw new NotImplementedException();
	}


	public PageResponse<IssueView> issues(LocalDate from, LocalDate to, EquipmentIssueStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	public IssueView draft(UUID mealId, IssueInput request) {
		throw new NotImplementedException();
	}


	public IssueView issueDetail(UUID mealId) {
		throw new NotImplementedException();
	}


	public IssueView cancelDraft(UUID issueId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	public IssueView issue(UUID issueId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	public CountView count(UUID issueId, UUID idempotencyKey, CountInput request) {
		throw new NotImplementedException();
	}


	public CountView countDetail(UUID issueId) {
		throw new NotImplementedException();
	}


	public DamageHandlingView handleDamage(UUID equipmentTypeId, UUID idempotencyKey, DamageHandlingInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<DamageHandlingView> damageHistory(UUID equipmentTypeId, PageQuery page) {
		throw new NotImplementedException();
	}
}
