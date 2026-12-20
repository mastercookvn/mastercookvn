package mastercookvn.mastercookvn.equipment;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import mastercookvn.mastercookvn.api.ApiTypes.MealProgress;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import mastercookvn.mastercookvn.staffing.StaffingService;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class EquipmentCountConcurrencyIT extends CommittedContractWorkflowFixture {
	@Autowired
	EquipmentOperations operations;

	@Autowired
	StaffingService staffing;

	@Autowired
	PlatformTransactionManager transactions;

	@MockitoSpyBean
	EquipmentStock stock;

	UUID issue;

	UUID line;

	UUID type;


	@Test
	void draftWaitsForCapacityGuardBeforeLockingTheMeal() throws Exception {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("draft-lock-" + UUID.randomUUID()));
		role("STOREKEEPER");
		var meal = issued.issuedMeals().getFirst().mealId();
		type = jdbc.queryForObject("select equipment_type_id from equipment_reservations where meal_id = ?", UUID.class,
				meal);
		var input = new IssueInput(List.of(new IssueLineInput(type, 1)));
		issue = operations.draft(meal, input).id();
		commitFixture();
		var transaction = new TransactionTemplate(transactions);
		var started = new CountDownLatch(1);
		var pending = new AtomicReference<Future<IssueView>>();
		try (var executor = Executors.newSingleThreadExecutor()) {
			transaction.executeWithoutResult(status -> {
				jdbc.queryForObject("select id from resource_capacity_guard where id = 1 for update", Integer.class);
				pending.set(executor.submit(() -> {
					try {
						role("STOREKEEPER");
						started.countDown();
						return operations.draft(meal, input);
					} finally {
						SecurityContextHolder.clearContext();
					}
				}));
				try {
					assertThat(started.await(10, TimeUnit.SECONDS)).isTrue();
				} catch (InterruptedException interrupted) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException(interrupted);
				}
				assertThatThrownBy(() -> pending.get().get(2, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
				assertThat(jdbc.queryForObject("select id from meals where id = ? for update nowait", UUID.class, meal))
						.isEqualTo(meal);
			});
			assertThat(pending.get().get(10, TimeUnit.SECONDS).id()).isEqualTo(issue);
		}
	}


	private void prepareIssuedMeal() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("count-race-" + UUID.randomUUID()));
		role("STOREKEEPER");
		var meal = issued.issuedMeals().getFirst().mealId();
		type = jdbc.queryForObject("select equipment_type_id from equipment_reservations where meal_id = ?", UUID.class,
				meal);
		staffing.progress(meal, UUID.randomUUID(), new ProgressInput(MealProgress.START_PREPARATION));
		var draft = operations.draft(meal, new IssueInput(List.of(new IssueLineInput(type, 1))));
		var physical = operations.issue(draft.id(), UUID.randomUUID());
		issue = physical.id();
		line = physical.lines().getFirst().id();
		staffing.progress(meal, UUID.randomUUID(), new ProgressInput(MealProgress.START_SERVICE));
		staffing.progress(meal, UUID.randomUUID(), new ProgressInput(MealProgress.FINISH_SERVICE));
		commitFixture();
	}


	@Test
	void concurrentCountsApplyOnce() throws Exception {
		prepareIssuedMeal();
		var key = UUID.randomUUID();
		var input = new CountInput(NOW, true, List.of(new CountLineInput(line, 1, 0, 0, 0, null)));
		var results = race(() -> {
			role("STOREKEEPER");
			return operations.count(issue, key, input).id();
		}, () -> {
			role("STOREKEEPER");
			return operations.count(issue, key, input).id();
		});
		assertThat(results.getFirst()).isEqualTo(results.getLast());
		assertThat(jdbc.queryForObject("select count(*) from count_reports where issue_id = ?", Long.class, issue))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("select ready from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(2);
		assertThat(jdbc.queryForObject("select in_use from equipment_types where id = ?", Integer.class, type))
				.isZero();
	}


	@Test
	void failureAfterCountWriteRollsBackStockAndCompensation() {
		prepareIssuedMeal();
		role("STOREKEEPER");
		doAnswer(invocation -> {
			invocation.callRealMethod();
			entities.flush();
			assertThat(jdbc.queryForObject("select count(*) from count_reports where issue_id = ?", Long.class, issue))
					.isEqualTo(1);
			throw new IllegalStateException("Injected failure after the physical return");
		}).when(stock).receive(any());
		try {
			assertThatThrownBy(() -> operations.count(issue, UUID.randomUUID(),
					new CountInput(NOW, true, List.of(new CountLineInput(line, 0, 1, 0, 1, "hư")))))
					.isInstanceOf(IllegalStateException.class);
			assertThat(jdbc.queryForObject("select count(*) from count_reports where issue_id = ?", Long.class, issue))
					.isZero();
			assertThat(jdbc.queryForObject("select damaged from equipment_types where id = ?", Integer.class, type))
					.isZero();
			assertThat(jdbc.queryForObject("select in_use from equipment_types where id = ?", Integer.class, type))
					.isEqualTo(1);
			assertThat(jdbc.queryForObject("select status from equipment_issues where id = ?", String.class, issue))
					.isEqualTo("ISSUED");
		} finally {
			reset(stock);
		}
	}


	@Override
	protected void removeEvidence() {
		jdbc.update(
				"delete from count_lines where count_report_id in (select id from count_reports where issue_id = ?)",
				issue);
		jdbc.update("delete from count_reports where issue_id = ?", issue);
		jdbc.update("delete from equipment_issue_revisions where issue_id = ?", issue);
		jdbc.update("delete from equipment_issue_lines where issue_id = ?", issue);
		jdbc.update("delete from equipment_issues where id = ?", issue);
	}
}
