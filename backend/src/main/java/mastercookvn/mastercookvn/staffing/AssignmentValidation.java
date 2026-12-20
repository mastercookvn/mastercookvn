package mastercookvn.mastercookvn.staffing;

import java.util.ArrayList;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.booking.StaffCommitments;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsInput;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AssignmentValidation {
	private final EntityManager entities;

	private final Validator validator;

	private final StaffShiftPolicy shifts;

	private final StaffCommitments commitments;

	public AssignmentValidation(EntityManager entities, Validator validator, StaffShiftPolicy shifts,
			StaffCommitments commitments) {
		this.entities = entities;
		this.validator = validator;
		this.shifts = shifts;
		this.commitments = commitments;
	}


	public void requireCommitments(BusinessSettingsInput policy) {
		commitments.requireAvailable(policy);
	}


	public void validateInput(StaffingDtos.AssignmentInput input) {
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new BookingConflictException("Thông tin phân công không hợp lệ.");
		}
	}


	public void validate(StaffAssignment assignment, Staff person, StaffingDtos.AssignmentInput input,
			BusinessSettingsInput policy) {
		if (!Staff.ACTIVE_STATUS.equals(person.getStatus())
				|| !person.getPosition().name().equals(input.position().name())) {
			throw new BookingConflictException("Nhân sự không đang làm hoặc không đúng vị trí.");
		}
		if (input.startsAt().isAfter(assignment.getMeal().getStartsAt().minusHours(policy.staffArrivalBeforeHours()))) {
			throw new BookingConflictException("Phải đến đủ sớm để chuẩn bị trước giờ phục vụ.");
		}
		var existing = new ArrayList<StaffShiftPolicy.Shift>();
		for (var other : entities.createQuery("""
				select a from StaffAssignment a where a.staff.id = :staff and a.status <> 'CANCELLED'
				""", StaffAssignment.class).setParameter("staff", person.getId()).getResultList()) {
			if (!other.getId().equals(assignment.getId())) {
				existing.add(new StaffShiftPolicy.Shift(other.getStartsAt(), other.getEndsAt()));
			}
		}
		shifts.validate(new StaffShiftPolicy.Shift(input.startsAt(), input.endsAt()), existing, policy);
	}
}
