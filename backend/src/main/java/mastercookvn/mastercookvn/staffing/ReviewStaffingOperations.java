package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

@Service
@Profile("api-review")
public class ReviewStaffingOperations implements StaffingOperations {
	public PageResponse<StaffView> staff(StaffFilter filter, PageQuery page) {
		throw new NotImplementedException();
	}


	public StaffView createStaff(StaffInput request) {
		throw new NotImplementedException();
	}


	public StaffView staffDetail(UUID staffId) {
		throw new NotImplementedException();
	}


	public StaffView updateStaff(UUID staffId, StaffInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<AssignmentView> assignments(AssignmentFilter filter, PageQuery page) {
		throw new NotImplementedException();
	}


	public AssignmentView assign(UUID mealId, UUID idempotencyKey, AssignmentInput request) {
		throw new NotImplementedException();
	}


	public AssignmentView updateAssignment(UUID assignmentId, AssignmentInput request) {
		throw new NotImplementedException();
	}


	public void removeAssignment(UUID assignmentId) {
		throw new NotImplementedException();
	}


	public MealProgressView progress(UUID mealId, UUID idempotencyKey, ProgressInput request) {
		throw new NotImplementedException();
	}
}
