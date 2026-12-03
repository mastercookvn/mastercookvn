package mastercookvn.mastercookvn.staffing;

import java.time.LocalDate;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "07. Staffing and operations")
public class StaffingController {
	private final StaffingService service;

	public StaffingController(StaffingService service) {
		this.service = service;
	}


	@GetMapping("/staff")
	@Operation(summary = "List staff profiles", description = "Sort fields: name (default: ascending), position. A staff profile does not require an account.")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-01; BR02; BR12")
	public PageResponse<StaffView> staff(@RequestParam(required = false) String q,
			@RequestParam(required = false) StaffPosition position, @RequestParam(required = false) StaffType type,
			@RequestParam(required = false) Boolean active, @Valid @ParameterObject PageQuery page) {
		return service.staff(q, position, type, active, page);
	}


	@PostMapping("/staff")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a staff profile")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-01; BR02; BR12")
	public StaffView createStaff(@Valid @RequestBody StaffInput request) {
		return service.createStaff(request);
	}


	@GetMapping("/staff/{staffId}")
	@Operation(summary = "Get a staff profile")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-01; BR12")
	public StaffView staffDetail(@PathVariable UUID staffId) {
		return service.staffDetail(staffId);
	}


	@PutMapping("/staff/{staffId}")
	@Operation(summary = "Update or deactivate a staff profile", description = "Inactive staff cannot receive new assignments. Review future assignments to arrange replacements.")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-01; BR12")
	public StaffView updateStaff(@PathVariable UUID staffId, @Valid @RequestBody StaffInput request) {
		return service.updateStaff(staffId, request);
	}


	@GetMapping("/staff-assignments")
	@Operation(summary = "List staff assignments", description = "from and to are inclusive dates in Vietnam time. Includes shifts overlapping the requested interval. Default sort: startsAt,asc.")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-01; UC-NS-02; BR12")
	public PageResponse<AssignmentView> assignments(@RequestParam LocalDate from, @RequestParam LocalDate to,
			@RequestParam(required = false) UUID staffId, @RequestParam(required = false) UUID mealId,
			@RequestParam(required = false) Boolean cancelled, @Valid @ParameterObject PageQuery page) {
		return service.assignments(from, to, staffId, mealId, cancelled, page);
	}


	@PostMapping("/meals/{mealId}/staff-assignments")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Assign a staff member to a meal", description = "Checks overlapping shifts, minimum rest, maximum daily hours, and arrival lead time. Assigned headcounts may differ from recommendations.")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-02; BR12; TS18; TS20–TS24")
	public AssignmentView assign(@PathVariable UUID mealId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody AssignmentInput request) {
		return service.assign(mealId, idempotencyKey, request);
	}


	@PutMapping("/staff-assignments/{assignmentId}")
	@Operation(summary = "Update a staff assignment", description = "Rechecks all scheduling constraints. Staff notifications are handled outside the system.")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-02; BR12")
	public AssignmentView updateAssignment(@PathVariable UUID assignmentId,
			@Valid @RequestBody AssignmentInput request) {
		return service.updateAssignment(assignmentId, request);
	}


	@DeleteMapping("/staff-assignments/{assignmentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Cancel a staff assignment", description = "Retains the audit trail. Does not record attendance or confirm shift completion.")
	@ApiAccess(value = HR_MANAGER, rules = "UC-NS-02; BR12")
	public void removeAssignment(@PathVariable UUID assignmentId) {
		service.removeAssignment(assignmentId);
	}


	@PostMapping("/meals/{mealId}/progress")
	@Operation(summary = "Advance meal service progress", description = "Only the next step is allowed; steps cannot be skipped or reversed. Finishing service selects AWAITING_COUNT or AWAITING_SETTLEMENT based on whether equipment was issued.")
	@ApiAccess(value = {CONSULTANT, STOREKEEPER}, rules = "UC-VH-01; BR11; BR13")
	public MealProgressView progress(@PathVariable UUID mealId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody ProgressInput request) {
		return service.progress(mealId, idempotencyKey, request);
	}
}
