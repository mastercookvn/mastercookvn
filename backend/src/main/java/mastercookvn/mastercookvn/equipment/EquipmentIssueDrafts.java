package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.MealRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class EquipmentIssueDrafts {
	private final EquipmentIssueRecords records;

	private final MealRepository meals;

	private final EquipmentStock stock;

	private final EquipmentDraftAudit audit;

	public EquipmentIssueDrafts(EquipmentIssueRecords records, MealRepository meals, EquipmentStock stock,
			EquipmentDraftAudit audit) {
		this.records = records;
		this.meals = meals;
		this.stock = stock;
		this.audit = audit;
	}


	public IssueView draft(UUID mealId, IssueInput input) {
		var meal = meals.findByIdForUpdate(mealId).orElseThrow(EquipmentMealNotFoundException::new);
		var existing = records.findByMeal(mealId);
		var issue = existing.isPresent() ? records.lock(existing.get().getId()) : new EquipmentIssue();
		if (existing.isPresent() && issue.getStatus() != EquipmentIssueStatus.DRAFT
				&& issue.getStatus() != EquipmentIssueStatus.CANCELLED) {
			throw new EquipmentIssueNotDraftException();
		}
		var typeIds = distinctTypes(input);
		var planned = stock.requirePlannedQuantities(mealId);
		var types = stock.findTypes(typeIds);
		if (existing.isEmpty()) {
			issue.setCode("XDC-%06d".formatted(records.nextCodeNumber()));
			issue.setMeal(meal);
		}
		issue.setStatus(EquipmentIssueStatus.DRAFT);
		issue.setIssuedBy(audit.actor());
		records.save(issue);
		if (existing.isPresent()) {
			records.deleteDraftLines(issue.getId());
		}
		records.saveLines(issue, input.lines(), types, planned);
		var view = records.view(issue);
		audit.record(view, "DRAFT");
		return view;
	}


	Map<UUID, Integer> issuePlan(UUID mealId) {
		if (meals.findById(mealId).isEmpty()) {
			throw new EquipmentMealNotFoundException();
		}
		return stock.plannedQuantities(mealId);
	}


	public IssueView cancel(UUID id) {
		var issue = records.lock(id);
		if (issue.getStatus() == EquipmentIssueStatus.CANCELLED) {
			return records.view(issue);
		}
		if (issue.getStatus() != EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}
		issue.setStatus(EquipmentIssueStatus.CANCELLED);
		var view = records.view(records.save(issue));
		audit.record(view, "CANCEL");
		return view;
	}


	public void issued(IssueView view) {
		audit.record(view, "ISSUE");
	}


	private static HashSet<UUID> distinctTypes(IssueInput input) {
		var ids = new HashSet<UUID>();
		for (var line : input.lines()) {
			if (!ids.add(line.equipmentTypeId())) {
				throw new DuplicateEquipmentLineException();
			}
		}
		return ids;
	}
}
