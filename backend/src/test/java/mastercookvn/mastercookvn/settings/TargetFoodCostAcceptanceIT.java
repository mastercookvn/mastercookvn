package mastercookvn.mastercookvn.settings;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.inventory.InventoryClosingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

class TargetFoodCostAcceptanceIT extends ContractWorkflowFixture {
	@Autowired
	SettingsService settings;

	@Autowired
	InventoryClosingService closing;

	UUID period;

	UUID closeKey;

	@BeforeEach
	void closedSource() {
		role("BRANCH_MANAGER");
		period = UUID.randomUUID();
		closeKey = UUID.randomUUID();
		jdbc.update("""
				insert into inventory_periods(id,month,status,dish_revenue,consumption_cost,actual_food_cost,
				ingredient_profit,counted_by_id,counted_at,closed_by_id,closed_at,close_idempotency_key)
				values (?,'2026-12-01','CLOSED',900000,225000,0.25,675000,?,?,?,?,?)
				""", period, ACTOR, NOW, ACTOR, NOW, closeKey);
	}


	@Test
	void undefinedActualCannotBecomeTarget() {
		jdbc.update("update inventory_periods set actual_food_cost = null, dish_revenue = 0 where id = ?", period);
		assertThatThrownBy(() -> settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID()))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
		assertThat(settings.currentSnapshot().values().targetFoodCost()).isEqualByComparingTo("0.35");
	}


	@Test
	void unclosedPeriodCannotBeAccepted() {
		jdbc.update("update inventory_periods set status = 'AWAITING_CLOSE', close_idempotency_key = null where id = ?",
				period);
		assertThatThrownBy(() -> settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID()))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
	}


	@Test
	void acceptanceRecordsSourceActorAndEffectiveAt() {
		var before = settings.currentSnapshot();
		var accepted = settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID());
		assertThat(accepted.targetFoodCost()).isEqualByComparingTo("0.25");
		assertThat(accepted.acceptedById()).isEqualTo(ACTOR);
		assertThat(accepted.effectiveAt().toInstant()).isEqualTo(NOW.toInstant());
		assertThat(accepted.sourceCloseKey()).isEqualTo(closeKey);
		assertThat(accepted.sourceOutdated()).isFalse();
		var after = settings.currentSnapshot();
		assertThat(after.values().targetFoodCost()).isEqualByComparingTo("0.25");
		assertThat(after.values()).usingRecursiveComparison().ignoringFields("targetFoodCost")
				.isEqualTo(before.values());
	}


	@Test
	void replayDoesNotCreateSecondAcceptance() {
		UUID key = UUID.randomUUID();
		var accepted = settings.acceptFoodCostSuggestion("2026-12", key);
		var manual = settings.currentSnapshot().values().toBuilder().targetFoodCost(new BigDecimal("0.41")).build();
		settings.update(manual);
		assertThat(settings.acceptFoodCostSuggestion("2026-12", key)).isEqualTo(accepted);
		assertThat(settings.currentSnapshot().values().targetFoodCost()).isEqualByComparingTo("0.41");
		assertThat(jdbc.queryForObject("select count(*) from target_food_cost_acceptances where id = ?", Integer.class,
				accepted.id())).isEqualTo(1);
	}


	@Test
	void sourceReopenFollowsAgreedInvalidationRule() {
		var accepted = settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID());
		closing.reopen("2026-12", UUID.randomUUID(),
				new mastercookvn.mastercookvn.inventory.InventoryDtos.PeriodReopenInput("Kiểm tra nguồn"));
		entities.flush();
		entities.clear();
		assertThat(settings.foodCostAcceptance(accepted.id()).sourceOutdated()).isTrue();
		assertThat(settings.currentSnapshot().values().targetFoodCost()).isEqualByComparingTo("0.25");
	}


	@Test
	void oldIssuedPricingIsUnchanged() {
		var before = jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class,
				issued.id());
		settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID());
		assertThat(
				jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class, issued.id()))
				.isEqualTo(before);
	}


	@Test
	void lockedSourceIsRefreshedBeforeAcceptingItsValue() {
		entities.find(mastercookvn.mastercookvn.inventory.InventoryPeriod.class, period);
		jdbc.update("update inventory_periods set status = 'AWAITING_CLOSE', close_idempotency_key = null where id = ?",
				period);
		assertThatThrownBy(() -> settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID()))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
	}


	@Test
	void nonManagerCannotApplyOrReadAcceptance() {
		var accepted = settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID());
		role("ACCOUNTANT");
		assertThatThrownBy(() -> settings.acceptFoodCostSuggestion("2026-12", UUID.randomUUID()))
				.isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> settings.foodCostAcceptance(accepted.id())).isInstanceOf(AccessDeniedException.class);
	}


	@Test
	void invalidSourceAndReusedMonthKeyAreClientErrors() throws Exception {
		var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
				.standaloneSetup(new SettingsController(settings))
				.setControllerAdvice(new mastercookvn.mastercookvn.api.ApiExceptionHandler()).build();
		String base = "/api/v1/business-settings/food-cost-acceptances/";
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(base + "not-a-month")
				.header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
		UUID key = UUID.randomUUID();
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(base + "2026-12")
				.header("Idempotency-Key", key))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(base + "2026-11")
				.header("Idempotency-Key", key))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict());
		jdbc.update("update inventory_periods set status = 'AWAITING_CLOSE', close_idempotency_key = null where id = ?",
				period);
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(base + "2026-12")
				.header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict());
		assertThat(jdbc.queryForObject("select count(*) from target_food_cost_acceptances where source_period_id = ?",
				Integer.class, period)).isEqualTo(1);
	}


	@Test
	void managerHttpCommandAndProvenanceReadRetainTheirAuthorization() throws Exception {
		var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
				.standaloneSetup(new SettingsController(settings))
				.setControllerAdvice(new mastercookvn.mastercookvn.api.ApiExceptionHandler()).build();
		String base = "/api/v1/business-settings/food-cost-acceptances/";
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(base + "2026-12")
				.header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.jsonPath("$.targetFoodCost").value(0.25));
		UUID id = jdbc.queryForObject("select id from target_food_cost_acceptances where source_period_id = ?",
				UUID.class, period);
		role("ACCOUNTANT");
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(base + id))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(base + "2026-12")
				.header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}
}
