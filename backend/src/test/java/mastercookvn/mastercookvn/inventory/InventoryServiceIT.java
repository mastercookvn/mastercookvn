package mastercookvn.mastercookvn.inventory;

import static mastercookvn.mastercookvn.inventory.InventoryDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
@Import({InventoryServiceIT.FixedClock.class, InventoryServiceIT.TestAccount.class})
class InventoryServiceIT {
	private static final PageQuery DEFAULT_PAGE = new PageQuery(null, null, null);

	@Autowired
	private IngredientPurchaseService purchases;

	@Autowired
	private InventoryPeriodService periods;

	@Autowired
	private InventoryClosingService closing;

	@Autowired
	private PriceProposalService proposals;

	@Autowired
	private JdbcTemplate jdbc;

	@PersistenceContext
	private EntityManager entityManager;

	private UUID storekeeper;

	private UUID beef;

	private UUID salt;

	private UUID orderId;

	@BeforeEach
	void isolateInventoryData() {
		// Everything below is rolled back with the test transaction; it only hides data
		// other tests may have left.
		jdbc.update("delete from price_proposal_lines");
		jdbc.update("delete from price_proposal_batches");
		jdbc.update("delete from inventory_period_events");
		jdbc.update("delete from inventory_lines");
		jdbc.update("delete from inventory_periods");
		jdbc.update("delete from ingredient_purchase_lines");
		jdbc.update("delete from ingredient_purchases");
		jdbc.update("update ingredients set active = false");
		storekeeper = account("0900000101");
		beef = ingredient("ITINV Bò", "kg", "70000");
		salt = ingredient("ITINV Muối", "g", "20");
		UUID customer = UUID.randomUUID();
		jdbc.update("insert into customers (id, name, phone) values (?, 'ITINV khách', '0900000199')", customer);
		orderId = UUID.randomUUID();
		jdbc.update("""
				insert into orders (id, code, customer_id, created_by_id, channel, status, created_at)
				values (?, 'ITINV-DT01', ?, ?, 'ON_BEHALF', 'ACCEPTED', now())
				""", orderId, customer, storekeeper);
		signIn(storekeeper);
	}


	@AfterEach
	void signOut() {
		SIGNED_IN.set(null);
	}


	@Test
	void purchaseSearchSupportsOptionalVietnamDateBounds() {
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-10-31T23:59:59+07:00", beef, "60000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-01T00:00:00+07:00", beef, "61000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-01T23:59:59+07:00", beef, "62000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-02T00:00:00+07:00", beef, "63000"));
		flushAndClear();

		java.time.LocalDate date = java.time.LocalDate.of(2026, 11, 1);
		assertThat(purchases.purchases(new PurchaseFilter(null, null, null, null), DEFAULT_PAGE).totalElements())
				.isEqualTo(4);
		assertThat(purchases.purchases(new PurchaseFilter(date, null, null, null), DEFAULT_PAGE).totalElements())
				.isEqualTo(3);
		assertThat(purchases.purchases(new PurchaseFilter(null, date, null, null), DEFAULT_PAGE).totalElements())
				.isEqualTo(3);
		assertThat(purchases.purchases(new PurchaseFilter(date, date, null, beef), DEFAULT_PAGE).items())
				.extracting(IngredientPurchaseView::code).containsExactlyInAnyOrder("PN-202611-0001", "PN-202611-0002");
		assertThat(purchases.purchases(new PurchaseFilter(date, date, null, salt), DEFAULT_PAGE).totalElements())
				.isZero();
	}


	@Test
	void recordsCountsAndClosesTheMonthAgainstPostgres() {
		UUID key = UUID.randomUUID();
		IngredientPurchaseView first = purchases.createPurchase(key,
				purchase("2026-11-05T09:00:00+07:00", beef, "60000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-15T09:00:00+07:00", beef, "70000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-25T09:00:00+07:00", beef, "80000"));
		flushAndClear();
		assertThat(first.code()).isEqualTo("PN-202611-0001");
		assertThat(purchases.createPurchase(key, purchase("2026-11-05T09:00:00+07:00", beef, "60000")).id())
				.isEqualTo(first.id());
		assertThat(purchases.purchases(new PurchaseFilter(null, null, "pn-202611", beef), DEFAULT_PAGE).totalElements())
				.isEqualTo(3);
		assertThat(purchases.purchases(new PurchaseFilter(java.time.LocalDate.of(2026, 11, 15),
				java.time.LocalDate.of(2026, 11, 15), null, null), DEFAULT_PAGE).items()).singleElement()
				.satisfies(view -> assertThat(view.code()).isEqualTo("PN-202611-0002"));

		periods.opening("2026-11", new OpeningInventoryInput(
				List.of(new OpeningInventoryLine(beef, new BigDecimal("10"), new BigDecimal("60000")))));
		periods.count("2026-11",
				new InventoryCountInput(true, List.of(new InventoryCountLine(beef, new BigDecimal("8"), " cuối tháng "),
						new InventoryCountLine(salt, BigDecimal.ZERO, null))));
		meal("2026-11-10T11:00:00+07:00", "COMPLETED", "24000000");
		meal("2026-11-12T11:00:00+07:00", "CANCELLED", "5000000");
		meal("2026-12-02T11:00:00+07:00", "PLANNED", "7000000");
		UUID planned = meal("2026-11-30T18:00:00+07:00", "PLANNED", "1000000");
		flushAndClear();

		signIn(account("0900000102"));
		assertThatThrownBy(() -> closing.close("2026-11", UUID.randomUUID()))
				.isInstanceOf(UnfinishedMealsInPeriodException.class);
		jdbc.update("update meals set status = 'CANCELLED' where id = ?", planned);
		InventoryPeriodView closed = closing.close("2026-11", UUID.randomUUID());
		flushAndClear();

		assertThat(closed.status()).isEqualTo(ApiTypes.InventoryPeriodStatus.CLOSED);
		assertThat(closed.dishRevenue()).isEqualByComparingTo("24000000");
		assertThat(closed.consumptionCost()).isEqualByComparingTo("2160000");
		assertThat(closed.actualFoodCost()).isEqualByComparingTo("0.09");
		assertThat(closed.ingredientProfit()).isEqualByComparingTo("21840000");
		InventoryLineView beefLine = periods.inventoryLines("2026-11", DEFAULT_PAGE).items().stream()
				.filter(line -> line.ingredientId().equals(beef)).findFirst().orElseThrow();
		assertThat(beefLine.averageUnitPrice()).isEqualByComparingTo("67500");
		assertThat(beefLine.closingValue()).isEqualByComparingTo("540000");
		assertThat(beefLine.notes()).isEqualTo("cuối tháng");
		assertThat(periods.targetFoodCostSuggestion("2026-11").suggestedTargetFoodCost()).isEqualByComparingTo("0.09");

		signIn(storekeeper);
		assertThatThrownBy(
				() -> purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-20T09:00:00+07:00", beef, "1")))
				.isInstanceOf(InventoryPeriodClosedException.class);
		InventoryLineView december = periods.inventoryLines("2026-12", DEFAULT_PAGE).items().stream()
				.filter(line -> line.ingredientId().equals(beef)).findFirst().orElseThrow();
		assertThat(december.openingQuantity()).isEqualByComparingTo("8");
		assertThat(december.openingValue()).isEqualByComparingTo("540000");

		periods.count("2026-12",
				new InventoryCountInput(true, List.of(new InventoryCountLine(beef, BigDecimal.ONE, null),
						new InventoryCountLine(salt, BigDecimal.ZERO, null))));
		signIn(account("0900000103"));
		PeriodReopenView reopened = closing.reopen("2026-11", UUID.randomUUID(), new PeriodReopenInput("Sai giá"));
		flushAndClear();
		assertThat(reopened.invalidatedLaterMonths()).containsExactly(YearMonth.of(2026, 12));
		assertThat(periods.period("2026-11").status()).isNull();
		assertThat(periods.period("2026-12").status()).isNull();
		assertThat(jdbc.queryForObject("select count(*) from inventory_period_events where event_type = 'REOPENED'",
				Long.class)).isEqualTo(1);
	}


	@Test
	void receiptEditInvalidatesSubmittedCount() {
		IngredientPurchaseView purchase = purchases.createPurchase(UUID.randomUUID(),
				purchase("2026-11-05T09:00:00+07:00", beef, "60000"));
		periods.count("2026-11",
				new InventoryCountInput(true, List.of(new InventoryCountLine(beef, new BigDecimal("4"), null),
						new InventoryCountLine(salt, BigDecimal.ZERO, null))));
		flushAndClear();
		assertThat(periods.period("2026-11").status()).isEqualTo(ApiTypes.InventoryPeriodStatus.AWAITING_CLOSE);

		IngredientPurchaseView updated = purchases.updatePurchase(purchase.id(),
				purchase("2026-11-06T09:00:00+07:00", beef, "61000"));
		flushAndClear();

		assertThat(updated.updatedById()).isEqualTo(storekeeper);
		assertThat(updated.lines()).singleElement()
				.satisfies(line -> assertThat(line.unitPrice()).isEqualByComparingTo("61000"));
		assertThat(periods.period("2026-11").status()).isNull();
		assertThatThrownBy(() -> purchases.createPurchase(UUID.randomUUID(),
				new IngredientPurchaseInput(OffsetDateTime.parse("2026-11-07T09:00:00+07:00"), "Chợ", null, null,
						List.of(new IngredientPurchaseLineInput(beef, "g", BigDecimal.ONE, BigDecimal.ONE)))))
				.isInstanceOf(PurchaseUnitMismatchException.class);
	}


	@Test
	void returnedCountRecordsTheActorAndReasonWithoutDiscardingQuantities() {
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-05T09:00:00+07:00", beef, "60000"));
		periods.count("2026-11",
				new InventoryCountInput(true, List.of(new InventoryCountLine(beef, new BigDecimal("4"), null),
						new InventoryCountLine(salt, BigDecimal.ZERO, null))));
		UUID manager = account("0900000105");
		signIn(manager);

		closing.returnToCount("2026-11", new CountReturnInput("  Kiểm lại số lượng  "));
		flushAndClear();

		assertThat(periods.period("2026-11").status()).isNull();
		assertThat(periods.inventoryLines("2026-11", DEFAULT_PAGE).items())
				.filteredOn(line -> line.ingredientId().equals(beef)).singleElement()
				.satisfies(line -> assertThat(line.actualClosingQuantity()).isEqualByComparingTo("4"));
		assertThat(jdbc.queryForObject("""
				select actor_id from inventory_period_events where event_type = 'RETURNED_TO_COUNT'
				""", UUID.class)).isEqualTo(manager);
		assertThat(jdbc.queryForObject("""
				select reason from inventory_period_events where event_type = 'RETURNED_TO_COUNT'
				""", String.class)).isEqualTo("Kiểm lại số lượng");
	}


	@Test
	void createsOneProposalBatchPerMonthAndAppliesDecisions() {
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-05T09:00:00+07:00", beef, "60000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-15T09:00:00+07:00", beef, "70000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-11-25T09:00:00+07:00", beef, "80000"));
		purchases.createPurchase(UUID.randomUUID(), purchase("2026-12-01T09:00:00+07:00", beef, "99000"));
		flushAndClear();

		PriceProposalBatchView batch = proposals.ensureCurrent(PriceProposalSource.ON_DEMAND);
		assertThat(proposals.ensureCurrent(PriceProposalSource.SCHEDULED).id()).isEqualTo(batch.id());
		flushAndClear();

		assertThat(batch.month()).isEqualTo(YearMonth.of(2026, 12));
		assertThat(batch.fromDate()).isEqualTo(OffsetDateTime.parse("2026-11-01T00:00:00+07:00"));
		PriceProposalLineView line = proposals.proposalLines(batch.id(), false, DEFAULT_PAGE).items().getFirst();
		assertThat(line.proposedPrice()).isEqualByComparingTo("71000");
		assertThat(line.previousPrice()).isEqualByComparingTo("70000");

		signIn(account("0900000104"));
		UUID key = UUID.randomUUID();
		proposals.decision(line.id(), key,
				new PriceDecisionInput(ApiTypes.PriceDecision.ADJUSTED, new BigDecimal("72000")));
		flushAndClear();

		assertThat(jdbc.queryForObject("select current_price from ingredients where id = ?", BigDecimal.class, beef))
				.isEqualByComparingTo("72000");
		assertThat(
				jdbc.queryForObject("select status from price_proposal_batches where id = ?", String.class, batch.id()))
				.isEqualTo("COMPLETED");
		assertThat(proposals.decision(line.id(), key, new PriceDecisionInput(ApiTypes.PriceDecision.SKIPPED, null))
				.decision()).isEqualTo(ApiTypes.PriceDecision.ADJUSTED);
		assertThatThrownBy(() -> proposals.decision(line.id(), UUID.randomUUID(),
				new PriceDecisionInput(ApiTypes.PriceDecision.SKIPPED, null)))
				.isInstanceOf(PriceProposalLineAlreadyProcessedException.class);
	}


	private IngredientPurchaseInput purchase(String at, UUID ingredient, String unitPrice) {
		String unit = ingredient.equals(beef) ? "kg" : "g";
		return new IngredientPurchaseInput(OffsetDateTime.parse(at), "ITINV Cửa hàng A", "0901234567", null, List.of(
				new IngredientPurchaseLineInput(ingredient, unit, new BigDecimal("10"), new BigDecimal(unitPrice))));
	}


	private UUID account(String phone) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into accounts (id, phone, password_hash, display_name, status)
				values (?, ?, 'not-a-real-hash', 'ITINV', 'ACTIVE')
				""", id, phone);
		return id;
	}


	private UUID ingredient(String name, String unit, String price) {
		UUID id = UUID.randomUUID();
		jdbc.update(
				"insert into ingredients (id, name, standard_unit, current_price, active) values (?, ?, ?, ?, true)",
				id, name, unit, new BigDecimal(price));
		return id;
	}


	private UUID meal(String startsAt, String status, String dishAmount) {
		UUID id = UUID.randomUUID();
		OffsetDateTime start = OffsetDateTime.parse(startsAt);
		jdbc.update("""
				insert into meals (id, order_id, event_type, address, starts_at, ends_at, original_serving_tables,
					serving_tables, setup_tables, setup_chairs, status)
				values (?, ?, 'Tiệc cưới', 'ITINV', ?, ?, 10, 10, 10, 100, ?)
				""", id, orderId, start, start.plusHours(3), status);
		jdbc.update("""
				insert into meal_prices (id, meal_id, dish_amount, service_amount, delivery_fee, surcharge, tax_rate,
					tax_amount, rounding_difference, total)
				values (?, ?, ?, 0, 0, 0, 0, 0, 0, ?)
				""", UUID.randomUUID(), id, new BigDecimal(dishAmount), new BigDecimal(dishAmount));
		return id;
	}


	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}


	private static void signIn(UUID accountId) {
		SIGNED_IN.set(accountId);
	}

	static final AtomicReference<UUID> SIGNED_IN = new AtomicReference<>();

	@TestConfiguration(proxyBeanMethods = false)
	static class TestAccount {
		@Bean
		CurrentAccount currentAccount() {
			return new CurrentAccount() {
				@Override
				public Optional<UUID> accountId() {
					return Optional.ofNullable(SIGNED_IN.get());
				}


				@Override
				public UUID requireAccountId() {
					return accountId().orElseThrow();
				}
			};
		}
	}


	@TestConfiguration(proxyBeanMethods = false)
	static class FixedClock {
		@Bean
		Clock inventoryTestClock() {
			return Clock.fixed(Instant.parse("2026-12-01T01:05:00Z"), ZoneOffset.UTC);
		}
	}
}
