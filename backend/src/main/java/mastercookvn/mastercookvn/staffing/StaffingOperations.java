package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

public interface StaffingOperations {
	PageResponse<StaffView> staff(StaffFilter filter, PageQuery page);


	StaffView createStaff(StaffInput request);


	StaffView staffDetail(UUID staffId);


	StaffView updateStaff(UUID staffId, StaffInput request);


	PageResponse<AssignmentView> assignments(AssignmentFilter filter, PageQuery page);


	AssignmentView assign(UUID mealId, UUID idempotencyKey, AssignmentInput request);


	AssignmentView updateAssignment(UUID assignmentId, AssignmentInput request);


	void removeAssignment(UUID assignmentId);


	MealProgressView progress(UUID mealId, UUID idempotencyKey, ProgressInput request);
}
