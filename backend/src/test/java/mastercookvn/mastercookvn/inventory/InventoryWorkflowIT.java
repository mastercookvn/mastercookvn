package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.inventory.InventoryDtos.*;
import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.api.ApiTypes.MealProgress;
import mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import mastercookvn.mastercookvn.staffing.StaffingService;
import mastercookvn.mastercookvn.equipment.EquipmentOperations;
import mastercookvn.mastercookvn.equipment.EquipmentDtos.IssueInput;
import mastercookvn.mastercookvn.equipment.EquipmentDtos.IssueLineInput;
import mastercookvn.mastercookvn.contracts.ContractDtos.CancellationInput;
import mastercookvn.mastercookvn.payments.PaymentDtos.ManualPaymentInput;
import mastercookvn.mastercookvn.payments.PaymentDtos.AllocationInput;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class InventoryWorkflowIT extends ContractWorkflowFixture {
	@Autowired
	private IngredientPurchaseService purchases;

	@Autowired
	private InventoryPeriodService periods;

	@Autowired
	private InventoryClosingService closing;

	@Autowired
	private StaffingService staffing;

	@Autowired
	private EquipmentOperations equipment;

	private UUID ingredient;

	@Override
	protected BigDecimal dishPrice() {
		return new BigDecimal("450000");
	}


	@Override
	protected OffsetDateTime mealStartsAt() {
		return OffsetDateTime.parse("2027-01-31T18:00:00Z");
	}


	@BeforeEach
	void prepareInventory() {
		jdbc.update("delete from inventory_period_events");
		jdbc.update("delete from inventory_lines");
		jdbc.update("delete from inventory_periods");
		jdbc.update("delete from ingredient_purchase_lines");
		jdbc.update("delete from ingredient_purchases");
		jdbc.update("update ingredients set active = false");
		ingredient = UUID.randomUUID();
		jdbc.update("""
				insert into ingredients(id,name,standard_unit,current_price,active)
				values (?,'E1 nguyên liệu','kg',20000,true)
				""", ingredient);
		purchases.createPurchase(UUID.randomUUID(),
				new IngredientPurchaseInput(OffsetDateTime.parse("2027-02-05T09:00:00+07:00"), "E1 nhà cung cấp", null,
						null, List.of(new IngredientPurchaseLineInput(ingredient, "kg", new BigDecimal("10"),
								new BigDecimal("20000")))));
		periods.opening("2027-02", new OpeningInventoryInput(
				List.of(new OpeningInventoryLine(ingredient, new BigDecimal("10"), new BigDecimal("10000")))));
		periods.count("2027-02",
				new InventoryCountInput(true, List.of(new InventoryCountLine(ingredient, new BigDecimal("5"), null))));
	}


	@Test
	void servedRevenueUsesVietnamStartMonthNotPaymentMonth() {
		serve();
		var value = closing.close("2027-02", UUID.randomUUID());
		assertThat(value.dishRevenue()).isEqualByComparingTo("900000");
		assertThat(value.consumptionCost()).isEqualByComparingTo("225000");
		assertThat(value.actualFoodCost()).isEqualByComparingTo("0.25");
		assertThat(value.ingredientProfit()).isEqualByComparingTo("675000");
		entities.flush();
		assertThat(jdbc.queryForObject("select average_unit_price from inventory_lines where ingredient_id = ?",
				BigDecimal.class, ingredient)).isEqualByComparingTo("15000");
		assertThat(jdbc.queryForObject("select count(*) from meals where order_id = ? and status = 'AWAITING_COUNT'",
				Long.class, issued.orderId())).isEqualTo(1);
	}


	@Test
	void unfinishedMealOrMissingPriceBlocksClose() {
		assertThatThrownBy(() -> closing.close("2027-02", UUID.randomUUID()))
				.isInstanceOf(UnfinishedMealsInPeriodException.class);
		serve();
		jdbc.update("delete from meal_prices where meal_id = ?", issued.issuedMeals().getFirst().mealId());
		entities.clear();
		assertThatThrownBy(() -> closing.close("2027-02", UUID.randomUUID()))
				.isInstanceOf(UnfinishedMealsInPeriodException.class);
	}


	@Test
	void reopeningRetainsTheOriginalClosingEvidence() {
		serve();
		closing.close("2027-02", UUID.randomUUID());
		closing.reopen("2027-02", UUID.randomUUID(), new PeriodReopenInput("Đối chiếu lại nguồn"));
		entities.flush();
		entities.clear();
		var archived = jdbc.queryForObject("""
				select closing_snapshot from inventory_period_events where event_type = 'REOPENED'
				""", String.class);
		assertThat(archived).contains("900000", "225000", "675000", ingredient.toString());
	}


	@Test
	void zeroDishRevenueRemainsUndefined() {
		role("CUSTOMER");
		contracts.requestCancellation(issued.orderId(), UUID.randomUUID(), new CancellationInput(
				issued.issuedMeals().stream().map(item -> item.mealId()).toList(), "Không tổ chức"));
		var value = closing.close("2027-02", UUID.randomUUID());
		assertThat(value.dishRevenue()).isZero();
		assertThat(value.actualFoodCost()).isNull();
	}


	@Test
	void onlyLatestClosedMonthCanReopenAndInvalidatesLaterSubmittedCounts() {
		serve();
		closing.close("2027-02", UUID.randomUUID());
		periods.count("2027-03",
				new InventoryCountInput(true, List.of(new InventoryCountLine(ingredient, new BigDecimal("5"), null))));
		closing.close("2027-03", UUID.randomUUID());
		assertThatThrownBy(() -> closing.reopen("2027-02", UUID.randomUUID(), new PeriodReopenInput("Đối chiếu")))
				.isInstanceOf(LaterInventoryPeriodClosedException.class);
		closing.reopen("2027-03", UUID.randomUUID(), new PeriodReopenInput("Đối chiếu kỳ mới nhất"));
		var result = closing.reopen("2027-02", UUID.randomUUID(), new PeriodReopenInput("Đối chiếu nguồn tháng trước"));
		assertThat(result.invalidatedLaterMonths()).containsExactly(java.time.YearMonth.of(2027, 3));
		assertThat(periods.period("2027-03").status()).isNull();
	}


	@Test
	void countCannotExceedOpeningPlusPurchases() {
		assertThatThrownBy(() -> periods.count("2027-02",
				new InventoryCountInput(true, List.of(new InventoryCountLine(ingredient, new BigDecimal("21"), null)))))
				.isInstanceOf(ClosingQuantityExceedsAvailableException.class);
	}


	@Test
	void zeroAvailabilityCannotHavePositiveClosingStock() {
		var empty = new Ingredient();
		empty.setName("Không có tồn hoặc nhập");
		empty.setStandardUnit("kg");
		empty.setCurrentPrice(BigDecimal.TEN);
		empty.setActive(true);
		entities.persist(empty);
		entities.flush();
		assertThatThrownBy(() -> periods.count("2027-02",
				new InventoryCountInput(true,
						List.of(new InventoryCountLine(ingredient, new BigDecimal("5"), null),
								new InventoryCountLine(empty.getId(), BigDecimal.ONE, null)))))
				.isInstanceOf(ClosingQuantityExceedsAvailableException.class);
	}


	private void serve() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("450000"), ManualPaymentMethod.CASH, NOW, "E1-DEPOSIT", null,
						issued.issuedMeals().stream()
								.map(meal -> new AllocationInput(meal.mealId(), new BigDecimal("225000"))).toList()));
		role("CONSULTANT");
		for (var meal : issued.issuedMeals()) {
			staffing.progress(meal.mealId(), UUID.randomUUID(), new ProgressInput(MealProgress.START_PREPARATION));
			if (meal.mealId().equals(issued.issuedMeals().getFirst().mealId())) {
				role("STOREKEEPER");
				var type = jdbc.queryForObject("select equipment_type_id from equipment_reservations where meal_id = ?",
						UUID.class, meal.mealId());
				var draft = equipment.draft(meal.mealId(), new IssueInput(List.of(new IssueLineInput(type, 1))));
				equipment.issue(draft.id(), UUID.randomUUID());
				role("CONSULTANT");
			}
			for (var action : List.of(MealProgress.START_SERVICE, MealProgress.FINISH_SERVICE)) {
				staffing.progress(meal.mealId(), UUID.randomUUID(), new ProgressInput(action));
			}
		}
	}
}
