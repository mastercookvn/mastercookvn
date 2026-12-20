package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.equipment.EquipmentOperations;
import mastercookvn.mastercookvn.staffing.StaffingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public class MealProgressIT extends ContractWorkflowFixture {
	@Autowired
	protected StaffingService staffing;

	@Autowired
	protected EquipmentOperations equipment;

	protected UUID meal;

	protected UUID type;

	@BeforeEach
	void activate() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("progress-" + UUID.randomUUID()));
		meal = issued.issuedMeals().getFirst().mealId();
		type = jdbc.queryForObject("select equipment_type_id from equipment_reservations where meal_id = ?", UUID.class,
				meal);
		role("CONSULTANT");
	}


	@Test
	void progressIsSequentialAndAttributed() {
		assertThatThrownBy(() -> step(MealProgress.START_SERVICE)).isInstanceOf(BookingConflictException.class);
		var preparing = step(MealProgress.START_PREPARATION);
		assertThat(preparing.status()).isEqualTo(MealStatus.PREPARING);
		assertThat(preparing.updatedById()).isEqualTo(ACTOR);
		assertThat(preparing.updatedAt().toInstant()).isEqualTo(NOW.toInstant());
		assertThat(step(MealProgress.START_SERVICE).status()).isEqualTo(MealStatus.SERVING);
		assertThat(step(MealProgress.FINISH_SERVICE).status()).isEqualTo(MealStatus.AWAITING_SETTLEMENT);
		assertThatThrownBy(() -> step(MealProgress.START_PREPARATION)).isInstanceOf(BookingConflictException.class);
	}


	@Test
	void serviceRequiresAnActiveContractAndOperationalRole() {
		jdbc.update("update contracts set status = 'EXPIRED' where id = ?", issued.id());
		entities.clear();
		assertThatThrownBy(() -> step(MealProgress.START_PREPARATION)).isInstanceOf(BookingConflictException.class);
		role("CUSTOMER");
		assertThatThrownBy(() -> step(MealProgress.START_PREPARATION))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
	}


	@Test
	void finishingIssuedMealRequiresCountAndRetainsCleaningWindow() {
		step(MealProgress.START_PREPARATION);
		role("STOREKEEPER");
		var draft = equipment.draft(meal, new IssueInput(List.of(new IssueLineInput(type, 1))));
		var issuedGear = equipment.issue(draft.id(), UUID.randomUUID());
		assertThat(equipment.issue(draft.id(), UUID.randomUUID()).id()).isEqualTo(issuedGear.id());
		var end = jdbc.queryForObject("select ends_at from equipment_reservations where meal_id = ?",
				java.time.OffsetDateTime.class, meal);
		step(MealProgress.START_SERVICE);
		assertThat(step(MealProgress.FINISH_SERVICE).status()).isEqualTo(MealStatus.AWAITING_COUNT);
		var line = issuedGear.lines().getFirst().id();
		var key = UUID.randomUUID();
		var count = new CountInput(NOW, true, List.of(new CountLineInput(line, 1, 0, 0, 0, null)));
		var returned = equipment.count(issuedGear.id(), key, count);
		assertThat(equipment.count(issuedGear.id(), key, count).id()).isEqualTo(returned.id());
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, meal))
				.isEqualTo("AWAITING_SETTLEMENT");
		assertThat(jdbc.queryForObject("select in_use from equipment_types where id = ?", Integer.class, type))
				.isZero();
		assertThat(jdbc.queryForObject("select ends_at from equipment_reservations where meal_id = ?",
				java.time.OffsetDateTime.class, meal)).isEqualTo(end);
	}


	protected MealProgressView step(MealProgress action) {
		return staffing.progress(meal, UUID.randomUUID(), new ProgressInput(action));
	}


	@Test
	void progressReplayKeepsItsOriginalResultAndRejectsChangedPayload() {
		var key = UUID.randomUUID();
		var original = staffing.progress(meal, key, new ProgressInput(MealProgress.START_PREPARATION));
		step(MealProgress.START_SERVICE);
		assertThat(staffing.progress(meal, key, new ProgressInput(MealProgress.START_PREPARATION))).isEqualTo(original);
		assertThatThrownBy(() -> staffing.progress(meal, key, new ProgressInput(MealProgress.FINISH_SERVICE)))
				.isInstanceOf(BookingConflictException.class);
		assertThat(jdbc.queryForObject("select count(*) from meal_progress_events where meal_id = ?", Long.class, meal))
				.isEqualTo(2);
	}
}
