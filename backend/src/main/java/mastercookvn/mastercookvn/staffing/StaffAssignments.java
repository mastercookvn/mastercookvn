package mastercookvn.mastercookvn.staffing;

import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class StaffAssignments {
	private final EntityManager entities;

	private final AssignmentContext context;

	private final AssignmentRecords records;

	private final AssignmentValidation validation;

	public StaffAssignments(EntityManager entities, AssignmentContext context, AssignmentRecords records,
			AssignmentValidation validation) {
		this.entities = entities;
		this.context = context;
		this.records = records;
		this.validation = validation;
	}


	public AssignmentView create(UUID mealId, UUID key, AssignmentInput input) {
		context.lock();
		var actor = context.actor();
		var replay = records.replay(actor.getId(), key, mealId, input);
		if (replay != null) {
			return AssignmentRecords.view(find(replay));
		}
		var meal = entities.find(Meal.class, mealId);
		if (meal == null) {
			throw new BookingNotFoundException();
		}
		context.requireMeal(meal);
		var assignment = new StaffAssignment();
		assignment.setMeal(meal);
		assignment.setAssignedBy(actor);
		var policy = apply(assignment, input);
		entities.persist(assignment);
		entities.flush();
		validation.requireCommitments(policy);
		records.audit(assignment, actor.getId(), "CREATE");
		records.complete(actor.getId(), key, assignment.getId());
		return AssignmentRecords.view(assignment);
	}


	public AssignmentView update(UUID id, AssignmentInput input) {
		context.lock();
		var assignment = find(id);
		context.requireMeal(assignment.getMeal());
		if ("CANCELLED".equals(assignment.getStatus())) {
			throw new BookingConflictException("Không sửa phân công đã hủy.");
		}
		var policy = apply(assignment, input);
		entities.flush();
		validation.requireCommitments(policy);
		records.audit(assignment, context.actor().getId(), "UPDATE");
		return AssignmentRecords.view(assignment);
	}


	public void remove(UUID id) {
		context.lock();
		var assignment = find(id);
		context.requireMeal(assignment.getMeal());
		if ("CANCELLED".equals(assignment.getStatus())) {
			return;
		}
		entities.lock(assignment.getStaff(), LockModeType.PESSIMISTIC_WRITE);
		assignment.setStatus("CANCELLED");
		entities.flush();
		records.audit(assignment, context.actor().getId(), "CANCEL");
	}


	private StaffAssignment find(UUID id) {
		var assignment = entities.find(StaffAssignment.class, id);
		if (assignment == null) {
			throw new BookingNotFoundException();
		}
		entities.refresh(assignment);
		return assignment;
	}


	private BusinessSettingsInput apply(StaffAssignment assignment, AssignmentInput input) {
		validation.validateInput(input);
		var ids = new TreeSet<UUID>();
		ids.add(input.staffId());
		if (assignment.getStaff() != null) {
			ids.add(assignment.getStaff().getId());
		}
		for (var id : ids) {
			var person = entities.find(Staff.class, id, LockModeType.PESSIMISTIC_WRITE);
			if (person == null) {
				throw new StaffNotFoundException();
			}
			entities.refresh(person);
		}
		var staff = entities.find(Staff.class, input.staffId());
		var policy = context.policy();
		validation.validate(assignment, staff, input, policy);
		assignment.setStaff(staff);
		assignment.setPosition(StaffPosition.valueOf(input.position().name()));
		assignment.setTask(input.task() == null || input.task().isBlank() ? null : input.task().strip());
		assignment.setStartsAt(input.startsAt());
		assignment.setEndsAt(input.endsAt());
		assignment.setStatus("ASSIGNED");
		return policy;
	}
}
