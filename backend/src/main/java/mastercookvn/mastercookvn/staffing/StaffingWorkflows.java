package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class StaffingWorkflows {
	private final AssignmentService assignments;

	private final MealProgressCommands progress;

	public StaffingWorkflows(AssignmentService assignments, MealProgressCommands progress) {
		this.assignments = assignments;
		this.progress = progress;
	}


	public PageResponse<AssignmentView> assignments(AssignmentFilter filter, PageQuery page) {
		return assignments.assignments(filter, page);
	}


	public AssignmentView assign(UUID meal, UUID key, AssignmentInput input) {
		return assignments.assign(meal, key, input);
	}


	public AssignmentView update(UUID id, AssignmentInput input) {
		return assignments.update(id, input);
	}


	public void remove(UUID id) {
		assignments.remove(id);
	}


	public MealProgressView progress(UUID meal, UUID key, ProgressInput input) {
		return progress.advance(meal, key, input);
	}
}
