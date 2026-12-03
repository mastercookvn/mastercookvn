package mastercookvn.mastercookvn.staffing;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

@Service
public class StaffingService {
	public PageResponse<StaffView> staff(String q, StaffPosition position, StaffType type, Boolean active,
			PageQuery page) {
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


	public PageResponse<AssignmentView> assignments(LocalDate from, LocalDate to, UUID staffId, UUID mealId,
			Boolean cancelled, PageQuery page) {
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
