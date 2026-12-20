package mastercookvn.mastercookvn.equipment;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.staffing.StaffingService;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import mastercookvn.mastercookvn.api.ApiTypes.MealProgress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class EquipmentWorkflowIT extends ContractWorkflowFixture {
	@Autowired
	EquipmentOperations equipment;

	@Autowired
	StaffingService staffing;

	UUID meal;

	UUID type;

	@BeforeEach
	void activate() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("gear-" + UUID.randomUUID()));
		meal = issued.issuedMeals().getFirst().mealId();
		type = jdbc.queryForObject("select equipment_type_id from equipment_reservations where meal_id = ?", UUID.class,
				meal);
		role("STOREKEEPER");
	}


	@Test
	void cancelledDraftGetsANewAuditedRevisionWithTheSameIssueIdentity() {
		var input = new IssueInput(List.of(new IssueLineInput(type, 1)));
		var first = equipment.draft(meal, input);
		equipment.cancelDraft(first.id(), UUID.randomUUID());
		var replacement = equipment.draft(meal, new IssueInput(List.of(new IssueLineInput(type, 2))));
		assertThat(replacement.id()).isEqualTo(first.id());
		assertThat(replacement.lines().getFirst().quantity()).isEqualTo(2);
		assertThat(replacement.status()).isEqualTo(mastercookvn.mastercookvn.api.ApiTypes.EquipmentIssueStatus.DRAFT);
		assertThat(jdbc.queryForObject("select count(*) from equipment_issues where meal_id = ?", Long.class, meal))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select count(*) from equipment_issue_revisions where issue_id = ? and action = 'CANCEL'
				""", Long.class, first.id())).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select content_snapshot from equipment_issue_revisions where issue_id = ? and action = 'CANCEL'
				""", String.class, first.id())).contains("\"quantity\":1");
		assertThat(jdbc.queryForObject("""
				select recorded_by_id from equipment_issue_revisions where issue_id = ? and action = 'CANCEL'
				""", UUID.class, first.id())).isEqualTo(ACTOR);
		assertThat(jdbc.queryForObject("select ready from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(2);
	}


	@Test
	void onePercentLossIsExemptAndTwoPercentChargesTheFullSelectedSnapshotQuantity() {
		var first = issueHundred(meal);
		var one = equipment.count(first.id(), UUID.randomUUID(), new CountInput(NOW, true,
				List.of(new CountLineInput(first.lines().getFirst().id(), 99, 0, 1, 1, "mất"))));
		assertThat(one.totalCompensation()).isZero();
		assertThat(one.lines().getFirst().customerLiableQuantity()).isZero();
		assertThat(jdbc.queryForObject("select owned from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(100);

		var other = issued.issuedMeals().getLast().mealId();
		var second = issueHundred(other);
		jdbc.update("update equipment_types set compensation = 90000 where id = ?", type);
		entities.clear();
		var input = new CountInput(NOW, true,
				List.of(new CountLineInput(second.lines().getFirst().id(), 98, 1, 1, 2, "hư và mất")));
		var two = equipment.count(second.id(), UUID.randomUUID(), input);
		assertThat(two.totalCompensation()).isEqualByComparingTo("30000");
		assertThat(two.lines().getFirst().customerLiableQuantity()).isEqualTo(2);
		assertThat(jdbc.queryForObject("select owned from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(100);
		assertThat(jdbc.queryForObject("select ready from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(99);
		assertThat(jdbc.queryForObject("select damaged from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("select in_use from equipment_types where id = ?", Integer.class, type))
				.isZero();
		assertThat(jdbc.queryForObject("""
				select owned = ready + in_use + damaged from equipment_types where id = ?
				""", Boolean.class, type)).isTrue();
		assertThatThrownBy(() -> equipment.count(second.id(), UUID.randomUUID(), input))
				.isInstanceOf(EquipmentCountConfirmedException.class);
	}


	private IssueView issueHundred(UUID target) {
		jdbc.update("update equipment_types set owned = 101, ready = 101, in_use = 0, damaged = 0 where id = ?", type);
		entities.clear();
		staffing.progress(target, UUID.randomUUID(), new ProgressInput(MealProgress.START_PREPARATION));
		var draft = equipment.draft(target, new IssueInput(List.of(new IssueLineInput(type, 100))));
		var result = equipment.issue(draft.id(), UUID.randomUUID());
		staffing.progress(target, UUID.randomUUID(), new ProgressInput(MealProgress.START_SERVICE));
		staffing.progress(target, UUID.randomUUID(), new ProgressInput(MealProgress.FINISH_SERVICE));
		return result;
	}
}
