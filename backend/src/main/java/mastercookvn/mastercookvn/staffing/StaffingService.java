package mastercookvn.mastercookvn.staffing;

import java.util.UUID;
import java.util.Set;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.accounts.AccountIdentityPolicy;
import mastercookvn.mastercookvn.booking.ResourceCapacityGuard;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

@Service
@Lazy
@Profile("!api-review")
public class StaffingService implements StaffingOperations {
	private final StaffRepository profiles;

	private final Validator validator;

	private final ResourceCapacityGuard capacity;

	private final AssignmentService assignments;

	public StaffingService(@Lazy StaffRepository profiles, Validator validator, @Lazy ResourceCapacityGuard capacity,
			@Lazy AssignmentService assignments) {
		this.profiles = profiles;
		this.validator = validator;
		this.capacity = capacity;
		this.assignments = assignments;
	}


	@Transactional(readOnly = true)
	public PageResponse<StaffView> staff(StaffFilter filter, PageQuery page) {
		requireHr();
		var pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), Set.of("name", "position"));
		String status = filter.active() == null ? null : filter.active() ? Staff.ACTIVE_STATUS : Staff.INACTIVE_STATUS;
		var match = new StaffRepository.StaffSearch(SearchPatterns.contains(filter.q()),
				filter.position() == null ? null : DomainTypes.StaffPosition.valueOf(filter.position().name()),
				filter.type() == null ? null : DomainTypes.StaffType.valueOf(filter.type().name()), status);
		return PageQueries.toResponse(profiles.search(match, pageable), StaffingService::view);
	}


	@Transactional
	public StaffView createStaff(StaffInput request) {
		requireHr();
		capacity.lock();
		var staff = new Staff();
		apply(staff, request);
		return view(save(staff));
	}


	@Transactional(readOnly = true)
	public StaffView staffDetail(UUID staffId) {
		requireHr();
		return view(profiles.findById(staffId).orElseThrow(StaffNotFoundException::new));
	}


	@Transactional
	public StaffView updateStaff(UUID staffId, StaffInput request) {
		requireHr();
		capacity.lock();
		var staff = profiles.findForUpdate(staffId).orElseThrow(StaffNotFoundException::new);
		apply(staff, request);
		return view(save(staff));
	}


	private void apply(Staff staff, StaffInput request) {
		if (!validator.validate(request).isEmpty()) {
			throw new IllegalArgumentException("Thông tin hồ sơ nhân sự không hợp lệ.");
		}
		staff.setPhone(AccountIdentityPolicy.normalizePhone(request.phone()));
		staff.setName(AccountIdentityPolicy.normalizeName(request.name()));
		staff.setType(DomainTypes.StaffType.valueOf(request.type().name()));
		staff.setPosition(DomainTypes.StaffPosition.valueOf(request.position().name()));
		staff.setStatus(request.active() ? Staff.ACTIVE_STATUS : Staff.INACTIVE_STATUS);
	}


	private Staff save(Staff staff) {
		try {
			return profiles.saveAndFlush(staff);
		} catch (DataIntegrityViolationException failure) {
			Throwable cause = failure;
			while (cause != null) {
				if (cause instanceof ConstraintViolationException violation
						&& "staff_phone_key".equals(violation.getConstraintName())) {
					throw new StaffPhoneConflictException();
				}
				cause = cause.getCause();
			}
			throw failure;
		}
	}


	private static StaffView view(Staff staff) {
		return new StaffView(staff.getId(), staff.getName(), staff.getPhone(),
				StaffType.valueOf(staff.getType().name()), StaffPosition.valueOf(staff.getPosition().name()),
				Staff.ACTIVE_STATUS.equals(staff.getStatus()));
	}


	private static void requireHr() {
		if (!ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.HR_MANAGER})) {
			throw new AccessDeniedException("Chỉ quản lý nhân sự được quản lý hồ sơ nhân sự.");
		}
	}


	@Transactional
	public PageResponse<AssignmentView> assignments(AssignmentFilter filter, PageQuery page) {
		return assignments.assignments(filter, page);
	}


	@Transactional
	public AssignmentView assign(UUID mealId, UUID idempotencyKey, AssignmentInput request) {
		return assignments.assign(mealId, idempotencyKey, request);
	}


	@Transactional
	public AssignmentView updateAssignment(UUID assignmentId, AssignmentInput request) {
		return assignments.update(assignmentId, request);
	}


	@Transactional
	public void removeAssignment(UUID assignmentId) {
		assignments.remove(assignmentId);
	}


	public MealProgressView progress(UUID mealId, UUID idempotencyKey, ProgressInput request) {
		throw new NotImplementedException();
	}
}
