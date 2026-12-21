package mastercookvn.mastercookvn.settings;

import static org.assertj.core.api.Assertions.*;

import java.util.UUID;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import mastercookvn.mastercookvn.inventory.InventoryClosingService;
import mastercookvn.mastercookvn.inventory.InventoryDtos.PeriodReopenInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TargetFoodCostConcurrencyIT extends CommittedContractWorkflowFixture {
	@Autowired
	SettingsService settings;

	@Autowired
	InventoryClosingService closing;

	UUID period;

	@BeforeEach
	void committedSource() {
		period = UUID.randomUUID();
		jdbc.update("""
				insert into inventory_periods(id,month,status,dish_revenue,consumption_cost,actual_food_cost,
				ingredient_profit,counted_by_id,counted_at,closed_by_id,closed_at,close_idempotency_key)
				values (?,'2026-12-01','CLOSED',900000,225000,0.25,675000,?,?,?,?,?)
				""", period, ACTOR, NOW, ACTOR, NOW, UUID.randomUUID());
		commitFixture();
	}


	@Test
	void acceptanceAndReopenCannotTreatTheSourceAsStillCurrent() throws Exception {
		var outcomes = race(() -> {
			role("BRANCH_MANAGER");
			try {
				settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID());
				return "ACCEPTED";
			} catch (mastercookvn.mastercookvn.application.ApplicationException conflict) {
				assertThat(conflict.getMessage()).isNotBlank();
				return "SOURCE_REOPENED";
			}
		}, () -> {
			role("ACCOUNTANT");
			closing.reopen("2026-12", UUID.randomUUID(), new PeriodReopenInput("Đối chiếu nguồn"));
			return "REOPENED";
		});
		assertThat(outcomes).contains("REOPENED");
		role("BRANCH_MANAGER");
		var ids = jdbc.queryForList("select id from target_food_cost_acceptances where source_period_id = ?",
				UUID.class, period);
		if (outcomes.contains("ACCEPTED")) {
			assertThat(ids).hasSize(1);
			assertThat(settings.foodCostAcceptance(ids.getFirst()).sourceOutdated()).isTrue();
			assertThat(settings.currentSnapshot().values().targetFoodCost()).isEqualByComparingTo("0.25");
		} else {
			assertThat(ids).isEmpty();
			assertThat(settings.currentSnapshot().values().targetFoodCost()).isEqualByComparingTo("0.35");
		}
	}


	@Test
	void concurrentReplayCreatesOnlyOneSettingsVersion() throws Exception {
		UUID key = UUID.randomUUID();
		var results = race(() -> {
			role("BRANCH_MANAGER");
			return settings.acceptFoodCostSuggestion("2026-12", key);
		}, () -> {
			role("BRANCH_MANAGER");
			return settings.acceptFoodCostSuggestion("2026-12", key);
		});
		assertThat(results.getFirst()).isEqualTo(results.getLast());
		assertThat(jdbc.queryForObject("select count(*) from target_food_cost_acceptances where source_period_id = ?",
				Integer.class, period)).isEqualTo(1);
	}


	@Override
	protected void removeEvidence() {
		var settingsIds = jdbc.queryForList(
				"select settings_id from target_food_cost_acceptances where source_period_id = ?", UUID.class, period);
		jdbc.update("delete from target_food_cost_acceptances where source_period_id = ?", period);
		for (var id : settingsIds) {
			jdbc.update("delete from deposit_refund_tiers where settings_id = ?", id);
			jdbc.update("delete from business_settings where id = ?", id);
		}
		jdbc.update("delete from inventory_period_events where period_id = ?", period);
		jdbc.update("delete from inventory_lines where period_id = ?", period);
		jdbc.update("delete from inventory_periods where id = ?", period);
	}
}
