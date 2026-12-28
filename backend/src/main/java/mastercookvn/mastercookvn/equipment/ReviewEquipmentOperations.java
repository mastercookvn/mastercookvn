package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("api-review")
public class ReviewEquipmentOperations implements EquipmentOperations {
	@Override
	public PageResponse<EquipmentTypeView> types(String q, Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public EquipmentTypeView createType(EquipmentTypeInput request) {
		throw new NotImplementedException();
	}


	@Override
	public EquipmentTypeView updateType(UUID equipmentTypeId, EquipmentTypeInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<EquipmentStockView> stock(String q, Boolean belowMinimum, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<EquipmentPurchaseView> purchases(LocalDate from, LocalDate to, UUID equipmentTypeId,
			PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public EquipmentPurchaseView purchase(UUID idempotencyKey, EquipmentPurchaseInput request) {
		throw new NotImplementedException();
	}


	@Override
	public EquipmentPurchaseView purchaseDetail(UUID purchaseId) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<IssueView> issues(LocalDate from, LocalDate to, EquipmentIssueStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public IssueView draft(UUID mealId, IssueInput request) {
		throw new NotImplementedException();
	}


	@Override
	public IssueView issueDetail(UUID mealId) {
		throw new NotImplementedException();
	}


	@Override
	public Map<UUID, Integer> issuePlan(UUID mealId) {
		throw new NotImplementedException();
	}


	@Override
	public IssueView cancelDraft(UUID issueId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	@Override
	public IssueView issue(UUID issueId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	@Override
	public CountView count(UUID issueId, UUID idempotencyKey, CountInput request) {
		throw new NotImplementedException();
	}


	@Override
	public CountView countDetail(UUID issueId) {
		throw new NotImplementedException();
	}


	@Override
	public DamageHandlingView handleDamage(UUID equipmentTypeId, UUID idempotencyKey, DamageHandlingInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<DamageHandlingView> damageHistory(UUID equipmentTypeId, PageQuery page) {
		throw new NotImplementedException();
	}
}
