package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!api-review")
public class EquipmentService implements EquipmentOperations {
	private final EquipmentTypeService types;

	private final EquipmentPurchaseService purchases;

	private final EquipmentIssueService issues;

	private final EquipmentCountService counts;

	@Lazy
	public EquipmentService(EquipmentTypeService types, EquipmentPurchaseService purchases,
			EquipmentIssueService issues, EquipmentCountService counts) {
		this.types = types;
		this.purchases = purchases;
		this.issues = issues;
		this.counts = counts;
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<EquipmentTypeView> types(String q, Boolean active, PageQuery page) {
		return types.types(q, active, page);
	}


	@Override
	@Transactional
	public EquipmentTypeView createType(EquipmentTypeInput request) {
		return types.createType(request);
	}


	@Override
	@Transactional
	public EquipmentTypeView updateType(UUID equipmentTypeId, EquipmentTypeInput request) {
		return types.updateType(equipmentTypeId, request);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<EquipmentStockView> stock(String q, Boolean belowMinimum, PageQuery page) {
		return types.stock(q, belowMinimum, page);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<EquipmentPurchaseView> purchases(LocalDate from, LocalDate to, UUID equipmentTypeId,
			PageQuery page) {
		return purchases.purchases(from, to, equipmentTypeId, page);
	}


	@Override
	@Transactional
	public EquipmentPurchaseView purchase(UUID idempotencyKey, EquipmentPurchaseInput request) {
		return purchases.purchase(idempotencyKey, request);
	}


	@Override
	@Transactional(readOnly = true)
	public EquipmentPurchaseView purchaseDetail(UUID purchaseId) {
		return purchases.purchaseDetail(purchaseId);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<IssueView> issues(LocalDate from, LocalDate to, ApiTypes.EquipmentIssueStatus status,
			PageQuery page) {
		return issues.issues(from, to, status, page);
	}


	@Override
	@Transactional
	public IssueView draft(UUID mealId, IssueInput request) {
		return issues.draft(mealId, request);
	}


	@Override
	@Transactional(readOnly = true)
	public IssueView issueDetail(UUID mealId) {
		return issues.issueDetail(mealId);
	}


	@Override
	@Transactional(readOnly = true)
	public Map<UUID, Integer> issuePlan(UUID mealId) {
		return issues.issuePlan(mealId);
	}


	@Override
	@Transactional
	public IssueView cancelDraft(UUID issueId, UUID idempotencyKey) {
		return issues.cancelDraft(issueId);
	}


	@Override
	@Transactional
	public IssueView issue(UUID issueId, UUID idempotencyKey) {
		return issues.issue(issueId);
	}


	@Override
	@Transactional
	public CountView count(UUID issueId, UUID idempotencyKey, CountInput request) {
		return counts.count(issueId, idempotencyKey, request);
	}


	@Override
	@Transactional(readOnly = true)
	public CountView countDetail(UUID issueId) {
		return counts.countDetail(issueId);
	}


	@Override
	@Transactional
	public DamageHandlingView handleDamage(UUID equipmentTypeId, UUID idempotencyKey, DamageHandlingInput request) {
		return types.handleDamage(equipmentTypeId, idempotencyKey, request);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<DamageHandlingView> damageHistory(UUID equipmentTypeId, PageQuery page) {
		return types.damageHistory(equipmentTypeId, page);
	}
}
