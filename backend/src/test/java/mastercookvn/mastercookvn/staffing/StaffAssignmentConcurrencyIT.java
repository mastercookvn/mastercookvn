package mastercookvn.mastercookvn.staffing;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.StaffPosition;
import mastercookvn.mastercookvn.api.ApiTypes.StaffType;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation;
import mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StaffAssignmentConcurrencyIT extends CommittedContractWorkflowFixture {
	@Autowired
	StaffingService staffing;

	UUID staff;

	@Test
	void concurrentAssignmentsCannotBookTheSamePersonTwice() throws Exception {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("ASSIGNMENT-RACE"));
		role("HR_MANAGER");
		staff = staffing
				.createStaff(new StaffInput("Nhân viên", "0900567896", StaffType.TEMPORARY, StaffPosition.SERVER, true))
				.id();
		commitFixture();
		var results = race(() -> assign(issued.issuedMeals().getFirst().mealId()),
				() -> assign(issued.issuedMeals().getLast().mealId()));
		assertThat(results).containsExactlyInAnyOrder("ASSIGNED", "CONFLICT");
		assertThat(
				jdbc.queryForObject("select count(*) from staff_assignments where staff_id = ?", Integer.class, staff))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select count(*) from staff_assignment_events e join staff_assignments a on a.id = e.assignment_id
				where a.staff_id = ?
				""", Integer.class, staff)).isEqualTo(1);
	}


	private String assign(UUID meal) {
		role("HR_MANAGER");
		var start = OffsetDateTime.parse("2027-01-12T08:00:00+07:00");
		try {
			staffing.assign(meal, UUID.randomUUID(),
					new AssignmentInput(staff, StaffPosition.SERVER, null, start, start.plusHours(6)));
			return "ASSIGNED";
		} catch (BookingConflictException expected) {
			return "CONFLICT";
		}
	}


	@Override
	protected void removeEvidence() {
		jdbc.update("delete from staff_assignment_commands where actor_id = ?", ACTOR);
		for (var table : java.util.List.of("staff_assignment_events", "staff_assignment_audit")) {
			jdbc.update("delete from " + table
					+ " where assignment_id in (select id from staff_assignments where staff_id = ?)", staff);
		}
		jdbc.update("delete from staff_assignments where staff_id = ?", staff);
		jdbc.update("delete from staff where id = ?", staff);
	}
}
