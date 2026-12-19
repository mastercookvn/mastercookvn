package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.equipment.EquipmentCountDetails.CountAssessment;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentCountService {
	private final EquipmentIssueRepository issues;

	private final EquipmentCountDetails details;

	private final EquipmentStock stock;

	private final EquipmentActors actors;

	public EquipmentCountService(EquipmentIssueRepository issues, EquipmentCountDetails details, EquipmentStock stock,
			EquipmentActors actors) {
		this.issues = issues;
		this.details = details;
		this.stock = stock;
		this.actors = actors;
	}


	CountView count(UUID issueId, UUID idempotencyKey, CountInput request) {
		actors.lockCapacity();
		EquipmentIssue issue = issues.findByIdForUpdate(issueId).orElseThrow(EquipmentIssueNotFoundException::new);
		Optional<CountReport> existing = details.find(issueId);
		if (existing.isPresent() && existing.get().getStatus() == CountReportStatus.CONFIRMED) {
			if (idempotencyKey.equals(existing.get().getIdempotencyKey())) {
				return details.view(existing.get());
			}
			throw new EquipmentCountConfirmedException();
		}
		requireCountable(issue);
		CountAssessment assessment = details.assess(issue, request);
		CountReport report = existing.orElseGet(CountReport::new);
		report.setIssue(issue);
		report.setCountedBy(actors.current());
		report.setCountedAt(request.countedAt());
		report.setStatus(request.confirm() ? CountReportStatus.CONFIRMED : CountReportStatus.DRAFT);
		report.setIdempotencyKey(idempotencyKey);
		details.save(report, existing.isPresent(), assessment);
		if (request.confirm()) {
			confirm(issue, assessment);
		}
		return details.view(report);
	}


	CountView countDetail(UUID issueId) {
		return details.view(details.find(issueId).orElseThrow(EquipmentCountNotFoundException::new));
	}


	private static void requireCountable(EquipmentIssue issue) {
		if (issue.getStatus() != EquipmentIssueStatus.ISSUED) {
			throw new EquipmentIssueNotIssuedException();
		}
		Meal meal = issue.getMeal();
		if (meal.getStatus() != MealStatus.AWAITING_COUNT && meal.getStatus() != MealStatus.CANCELLED) {
			throw new MealNotReadyForCountException();
		}
	}


	private void confirm(EquipmentIssue issue, CountAssessment assessment) {
		stock.receive(assessment);
		issue.setStatus(EquipmentIssueStatus.COUNTED);
		Meal meal = issue.getMeal();
		if (meal.getStatus() == MealStatus.AWAITING_COUNT) {
			meal.setStatus(MealStatus.AWAITING_SETTLEMENT);
			meal.setStatusUpdatedBy(actors.current());
			meal.setStatusUpdatedAt(actors.now());
		}
		// Ready returns still consume their reservation's cleaning window.
		stock.markIssued(meal.getId(), false);
	}
}
