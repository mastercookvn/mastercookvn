package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.booking.MealRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentIssueService {
	private static final String CODE_FORMAT = "XDC-%06d";

	private final EquipmentIssueRecords records;

	private final MealRepository meals;

	private final EquipmentStock stock;

	private final EquipmentActors actors;

	public EquipmentIssueService(EquipmentIssueRecords records, MealRepository meals, EquipmentStock stock,
			EquipmentActors actors) {
		this.records = records;
		this.meals = meals;
		this.stock = stock;
		this.actors = actors;
	}


	PageResponse<IssueView> issues(LocalDate from, LocalDate to, ApiTypes.EquipmentIssueStatus status, PageQuery page) {
		return records.issues(from, to, status, page);
	}


	IssueView draft(UUID mealId, IssueInput request) {
		Meal meal = meals.findByIdForUpdate(mealId).orElseThrow(EquipmentMealNotFoundException::new);
		Set<UUID> typeIds = distinctTypes(request);
		Optional<EquipmentIssue> existing = records.findByMeal(mealId);
		if (existing.isPresent() && existing.get().getStatus() != EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}
		EquipmentIssue issue = existing.orElseGet(() -> {
			EquipmentIssue created = new EquipmentIssue();
			created.setCode(CODE_FORMAT.formatted(records.nextCodeNumber()));
			created.setMeal(meal);
			created.setStatus(EquipmentIssueStatus.DRAFT);
			return created;
		});
		issue.setIssuedBy(actors.current());
		Map<UUID, Integer> planned = stock.plannedQuantities(mealId);
		Map<UUID, EquipmentType> types = stock.findTypes(typeIds);
		records.save(issue);
		if (existing.isPresent()) {
			records.deleteDraftLines(issue.getId());
		}
		records.saveLines(issue, request.lines(), types, planned);
		return records.view(issue);
	}


	IssueView issueDetail(UUID mealId) {
		return records.view(records.findByMeal(mealId).orElseThrow(EquipmentIssueNotFoundException::new));
	}


	IssueView cancelDraft(UUID issueId) {
		EquipmentIssue issue = records.lock(issueId);
		if (issue.getStatus() == EquipmentIssueStatus.CANCELLED) {
			return records.view(issue);
		}
		if (issue.getStatus() != EquipmentIssueStatus.DRAFT) {
			throw new EquipmentIssueNotDraftException();
		}
		issue.setStatus(EquipmentIssueStatus.CANCELLED);
		return records.view(records.save(issue));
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
		return records.view(records.save(issue));
	}


	private static Set<UUID> distinctTypes(IssueInput request) {
		Set<UUID> ids = new HashSet<>();
		for (IssueLineInput line : request.lines()) {
			if (!ids.add(line.equipmentTypeId())) {
				throw new DuplicateEquipmentLineException();
			}
		}
		return ids;
	}
}
