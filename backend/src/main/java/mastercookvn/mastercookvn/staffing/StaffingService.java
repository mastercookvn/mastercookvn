package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

@Service
public class StaffingService {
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
