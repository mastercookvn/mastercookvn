package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentIssueService {
	private final EquipmentIssueRecords records;

	private final EquipmentIssueDrafts drafts;

	private final EquipmentStock stock;

	private final EquipmentActors actors;

	public EquipmentIssueService(EquipmentIssueRecords records, EquipmentIssueDrafts drafts, EquipmentStock stock,
			EquipmentActors actors) {
		this.records = records;
		this.drafts = drafts;
		this.stock = stock;
		this.actors = actors;
	}


	PageResponse<IssueView> issues(LocalDate from, LocalDate to, ApiTypes.EquipmentIssueStatus status, PageQuery page) {
		return records.issues(from, to, status, page);
	}


	IssueView draft(UUID mealId, IssueInput request) {
		actors.lockCapacity();
		return drafts.draft(mealId, request);
	}


	IssueView issueDetail(UUID mealId) {
		return records.view(records.findByMeal(mealId).orElseThrow(EquipmentIssueNotFoundException::new));
	}


	Map<UUID, Integer> issuePlan(UUID mealId) {
		return drafts.issuePlan(mealId);
	}


	IssueView cancelDraft(UUID issueId) {
		actors.lockCapacity();
		return drafts.cancel(issueId);
	}


	IssueView issue(UUID issueId) {
		actors.lockCapacity();
		EquipmentIssue issue = records.lock(issueId);
		if (issue.getStatus() == EquipmentIssueStatus.ISSUED || issue.getStatus() == EquipmentIssueStatus.COUNTED) {
			return records.view(issue);
		}
		if (issue.getStatus() != EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}
		Meal meal = issue.getMeal();
		if (meal.getStatus() != MealStatus.PREPARING || !records.hasActiveContract(meal.getId())) {
			throw new MealNotReadyForIssueException();
		}
		OffsetDateTime now = stock.issue(meal, records.lines(issueId));
		issue.setStatus(EquipmentIssueStatus.ISSUED);
		issue.setIssuedAt(now);
		issue.setIssuedBy(actors.current());
		var view = records.view(records.save(issue));
		drafts.issued(view);
		return view;
	}


}
