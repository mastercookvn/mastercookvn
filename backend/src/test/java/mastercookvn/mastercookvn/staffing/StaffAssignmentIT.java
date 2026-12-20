package mastercookvn.mastercookvn.staffing;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;

import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StaffAssignmentIT extends ContractWorkflowFixture {
	@Autowired
	StaffingService staffing;

	UUID staff;

	UUID first;

	UUID second;

	final OffsetDateTime start = OffsetDateTime.parse("2027-01-12T08:00:00+07:00");

	@BeforeEach
	void prepareAssignments() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("STAFF-DEPOSIT"));
		role("HR_MANAGER");
		first = issued.issuedMeals().getFirst().mealId();
		second = issued.issuedMeals().getLast().mealId();
		staff = staffing
				.createStaff(new StaffInput("Nhân viên", "0900567897", StaffType.TEMPORARY, StaffPosition.SERVER, true))
				.id();
	}


	@Test
	void inactiveStaffCannotBeAssigned() {
		staffing.updateStaff(staff,
				new StaffInput("Nhân viên", "0900567897", StaffType.TEMPORARY, StaffPosition.SERVER, false));
		assertThatThrownBy(() -> assign(first, start, start.plusHours(6))).isInstanceOf(ApplicationException.class);
	}


	@Test
	void simultaneousAssignmentsDoNotOverlap() {
		assign(first, start, start.plusHours(6));
		assertThatThrownBy(() -> assign(second, start, start.plusHours(6))).isInstanceOf(ApplicationException.class);
	}


	@Test
	void arrivalIsAtLeastThreeHoursBeforeService() {
		assertThatThrownBy(() -> assign(first, start.plusSeconds(1), start.plusHours(6)))
				.isInstanceOf(ApplicationException.class);
		assertThat(assign(first, start, start.plusHours(6)).startsAt().toInstant()).isEqualTo(start.toInstant());
	}


	@Test
	void twelveHoursPerDayAllowedButMoreRejected() {
		assertThatThrownBy(() -> assign(first, start, start.plusHours(12).plusMinutes(1)))
				.isInstanceOf(ApplicationException.class);
		assertThat(assign(first, start, start.plusHours(12)).cancelled()).isFalse();
	}


	@Test
	void eightHoursRestAllowedButLessRejected() {
		assign(first, start, start.plusHours(12));
		moveSecond(start.plusDays(1));
		assertThatThrownBy(() -> assign(second, start.plusHours(20).minusMinutes(1), start.plusHours(22)))
				.isInstanceOf(ApplicationException.class);
		assertThat(assign(second, start.plusHours(20), start.plusHours(22)).staffId()).isEqualTo(staff);
	}


	@Test
	void overnightShiftSplitsAtVietnamMidnight() {
		var overnight = OffsetDateTime.parse("2027-01-11T20:00:00+07:00");
		assertThat(assign(first, overnight, overnight.plusHours(14)).cancelled()).isFalse();
	}


	@Test
	void updatingAssignmentExcludesItselfFromOverlapCheck() {
		var assignment = assign(first, start, start.plusHours(6));
		var updated = staffing.updateAssignment(assignment.id(), input(start, start.plusHours(5)));
		assertThat(updated.id()).isEqualTo(assignment.id());
		assertThat(updated.endsAt().toInstant()).isEqualTo(start.plusHours(5).toInstant());
	}


	@Test
	void removalRetainsAudit() {
		var assignment = assign(first, start, start.plusHours(6));
		staffing.removeAssignment(assignment.id());
		staffing.removeAssignment(assignment.id());
		assertThat(
				jdbc.queryForObject("select status from staff_assignments where id = ?", String.class, assignment.id()))
				.isEqualTo("CANCELLED");
		assertThat(jdbc.queryForObject("select cancelled_by_id from staff_assignment_audit where assignment_id = ?",
				UUID.class, assignment.id())).isEqualTo(ACTOR);
		assertThat(
				staffing.assignments(new AssignmentFilter(start.toLocalDate(), start.toLocalDate(), staff, first, true),
						new PageQuery(0, 20, null)).totalElements())
				.isEqualTo(1);
	}


	@Test
	void suggestedHeadcountIsNotHardMinimum() {
		var assignment = assign(first, start, start.plusHours(6));
		assertThat(assignment.assignedById()).isEqualTo(ACTOR);
		assertThat(
				jdbc.queryForObject("select count(*) from staff_assignments where meal_id = ?", Integer.class, first))
				.isEqualTo(1);
	}


	@Test
	void assignmentCannotConsumeAnotherMealsUnnamedCommitment() {
		jdbc.update("insert into meal_planned_staff(meal_id,position,quantity) values (?,'SERVER',1)", second);
		jdbc.update("""
				insert into staff_capacity_reservations(meal_id,contract_id,position,quantity,starts_at,ends_at,status)
				values (?,?,'SERVER',1,?,?,'CONFIRMED')
				""", second, issued.id(), start, start.plusHours(6));
		entities.clear();
		assertThatThrownBy(() -> assign(first, start, start.plusHours(6))).isInstanceOf(ApplicationException.class);
	}


	@Test
	void restIsCheckedAgainstTheFollowingShift() {
		moveSecond(start.plusDays(1));
		assign(second, start.plusHours(20), start.plusHours(26));
		assertThatThrownBy(() -> assign(first, start, start.plusHours(12).plusSeconds(1)))
				.isInstanceOf(ApplicationException.class);
		assertThat(assign(first, start, start.plusHours(12)).staffId()).isEqualTo(staff);
	}


	@Test
	void replayAndPositionAndRoleChecksPreserveHistory() {
		var key = UUID.randomUUID();
		var original = staffing.assign(first, key, input(start, start.plusHours(6)));
		assertThat(staffing.assign(first, key, input(start, start.plusHours(6)))).isEqualTo(original);
		assertThatThrownBy(() -> staffing.assign(first, key, input(start, start.plusHours(5))))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> staffing.assign(second, UUID.randomUUID(),
				new AssignmentInput(staff, StaffPosition.COOK, null, start, start.plusHours(6))))
				.isInstanceOf(ApplicationException.class);
		role("CONSULTANT");
		assertThatThrownBy(() -> staffing.assignments(
				new AssignmentFilter(start.toLocalDate(), start.toLocalDate(), null, null, null),
				new PageQuery(0, 20, null)))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
		assertThat(jdbc.queryForObject("select count(*) from staff_assignment_events where assignment_id = ?",
				Integer.class, original.id())).isEqualTo(1);
	}


	private AssignmentView assign(UUID meal, OffsetDateTime from, OffsetDateTime to) {
		return staffing.assign(meal, UUID.randomUUID(), input(from, to));
	}


	private AssignmentInput input(OffsetDateTime from, OffsetDateTime to) {
		return new AssignmentInput(staff, StaffPosition.SERVER, "Chuẩn bị bàn", from, to);
	}


	private void moveSecond(OffsetDateTime arrival) {
		jdbc.update("update meals set starts_at = ?, ends_at = ? where id = ?", arrival.plusHours(3),
				arrival.plusHours(6), second);
		entities.clear();
	}
}
