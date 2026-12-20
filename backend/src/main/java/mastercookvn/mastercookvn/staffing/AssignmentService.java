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
public class AssignmentService {
	private final StaffAssignments commands;

	private final AssignmentQueries queries;

	public AssignmentService(StaffAssignments commands, AssignmentQueries queries) {
		this.commands = commands;
		this.queries = queries;
	}


	public PageResponse<AssignmentView> assignments(AssignmentFilter filter, PageQuery page) {
		return queries.list(filter, page);
	}


	public AssignmentView assign(UUID meal, UUID key, AssignmentInput input) {
		return commands.create(meal, key, input);
	}


	public AssignmentView update(UUID id, AssignmentInput input) {
		return commands.update(id, input);
	}


	public void remove(UUID id) {
		commands.remove(id);
	}
}
