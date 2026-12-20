package mastercookvn.mastercookvn.inventory;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.ExecutionException;

import static mastercookvn.mastercookvn.inventory.InventoryDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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

@SpringBootTest
@ActiveProfiles("integration-test")
@Import({InventoryConcurrencyIT.FutureClock.class, InventoryConcurrencyIT.TestAccount.class})
class InventoryConcurrencyIT {
	private static final String SUPPLIER = "ITCONC nhà cung cấp";

	@Autowired
	private IngredientPurchaseService purchases;

	@Autowired
	private PriceProposalService proposals;

	@Autowired
	private JdbcTemplate jdbc;

	private final ExecutorService executor = Executors.newFixedThreadPool(2);

	private UUID account;

	private UUID ingredient;

	@BeforeEach
	void createData() {
		account = UUID.randomUUID();
		jdbc.update("""
				insert into accounts (id, phone, password_hash, display_name, status)
				values (?, '0900000301', 'not-a-real-hash', 'ITCONC', 'ACTIVE')
				""", account);
		ingredient = UUID.randomUUID();
		jdbc.update("""
				insert into ingredients (id, name, standard_unit, current_price, active)
				values (?, 'ITCONC Gạo', 'kg', 20000, true)
				""", ingredient);
	}


	@AfterEach
	void cleanUp() throws InterruptedException {
		executor.shutdownNow();
		executor.awaitTermination(10, TimeUnit.SECONDS);
		jdbc.update("""
				delete from price_proposal_lines where batch_id in
					(select id from price_proposal_batches where month = date '2091-03-01')
				""");
		jdbc.update("delete from price_proposal_batches where month = date '2091-03-01'");
		jdbc.update("""
				delete from ingredient_purchase_lines where receipt_id in
					(select id from ingredient_purchases where supplier_name = ?)
				""", SUPPLIER);
		jdbc.update("delete from ingredient_purchases where supplier_name = ?", SUPPLIER);
		jdbc.update("""
				delete from inventory_lines where period_id in
				(select id from inventory_periods where month = date '2091-02-01' and counted_by_id = ?)
				""", account);
		jdbc.update("delete from inventory_periods where month = date '2091-02-01'");
		jdbc.update("delete from ingredients where id = ?", ingredient);
		jdbc.update("delete from accounts where id = ?", account);
		SIGNED_IN.set(null);
	}


	@Test
	void concurrentPurchasesOfOneMonthGetDistinctCodes() throws Exception {
		signIn();
		List<IngredientPurchaseView> created = runTogether(
				() -> purchases.createPurchase(UUID.randomUUID(), purchase("2091-02-10T09:00:00+07:00")),
				() -> purchases.createPurchase(UUID.randomUUID(), purchase("2091-02-11T09:00:00+07:00")));

		assertThat(created).extracting(IngredientPurchaseView::code).containsExactlyInAnyOrder("PN-209102-0001",
				"PN-209102-0002");
		assertThat(jdbc.queryForObject("select count(*) from inventory_periods where month = date '2091-02-01'",
				Long.class)).isEqualTo(1);
	}


	@Test
	void scheduledAndOnDemandRunsCreateOneBatch() throws Exception {
		signIn();
		purchases.createPurchase(UUID.randomUUID(), purchase("2091-02-20T09:00:00+07:00"));

		List<PriceProposalBatchView> batches = runTogether(() -> proposals.ensureCurrent(PriceProposalSource.SCHEDULED),
				() -> proposals.ensureCurrent(PriceProposalSource.ON_DEMAND));

		assertThat(batches.get(0).id()).isEqualTo(batches.get(1).id());
		assertThat(jdbc.queryForObject("select count(*) from price_proposal_batches where month = date '2091-03-01'",
				Long.class)).isEqualTo(1);
		assertThat(jdbc.queryForObject("select count(*) from price_proposal_lines where batch_id = ?", Long.class,
				batches.get(0).id())).isEqualTo(1);
	}


	@SafeVarargs
	private <T> List<T> runTogether(Callable<T>... tasks) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		List<Future<T>> futures = new java.util.ArrayList<>();
		for (Callable<T> task : tasks) {
			futures.add(executor.submit(() -> {
				start.await(10, TimeUnit.SECONDS);
				return task.call();
			}));
		}
		start.countDown();
		List<T> results = new java.util.ArrayList<>();
		for (Future<T> future : futures) {
			results.add(future.get(30, TimeUnit.SECONDS));
		}
		return results;
	}


	private IngredientPurchaseInput purchase(String at) {
		return new IngredientPurchaseInput(OffsetDateTime.parse(at), SUPPLIER, null, null, List
				.of(new IngredientPurchaseLineInput(ingredient, "kg", new BigDecimal("5"), new BigDecimal("21000"))));
	}

	@Autowired
	private InventoryClosingService closing;

	@Autowired
	private InventoryPeriodService periods;

	@Autowired
	private PlatformTransactionManager transactions;

	@Test
	void closingWaitsForSourceGuardBeforeInspectingPeriods() throws Exception {
		signIn();
		var started = new CountDownLatch(1);
		var pending = new java.util.concurrent.atomic.AtomicReference<Future<?>>();
		new TransactionTemplate(transactions).executeWithoutResult(status -> {
			jdbc.queryForObject("select id from resource_capacity_guard where id = 1 for update", Integer.class);
			pending.set(executor.submit(() -> {
				started.countDown();
				closing.close("2091-02", UUID.randomUUID());
			}));
			try {
				assertThat(started.await(5, TimeUnit.SECONDS)).isTrue();
				assertThatThrownBy(() -> pending.get().get(2, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException(interrupted);
			}
		});
		assertThatThrownBy(() -> pending.get().get(10, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
				.hasCauseInstanceOf(InventoryPeriodNotFoundException.class);
	}


	@Test
	void receiptEditAndClosingSerializeWithoutClosingStaleCounts() throws Exception {
		signIn();
		var receipt = purchases.createPurchase(UUID.randomUUID(), purchase("2091-02-10T09:00:00+07:00"));
		periods.opening("2091-02", new OpeningInventoryInput(
				List.of(new OpeningInventoryLine(ingredient, new BigDecimal("5"), new BigDecimal("10000")))));
		var counts = jdbc.queryForList("select id from ingredients where active = true", UUID.class).stream().map(
				id -> new InventoryCountLine(id, id.equals(ingredient) ? new BigDecimal("5") : BigDecimal.ZERO, null))
				.toList();
		periods.count("2091-02", new InventoryCountInput(true, counts));
		var edited = new IngredientPurchaseInput(receipt.enteredAt(), SUPPLIER, null, null, List
				.of(new IngredientPurchaseLineInput(ingredient, "kg", new BigDecimal("5"), new BigDecimal("22000"))));

		var results = runTogether(() -> {
			try {
				closing.close("2091-02", UUID.randomUUID());
				return "CLOSED";
			} catch (InventoryPeriodNotAwaitingCloseException expected) {
				return "COUNT_INVALIDATED";
			}
		}, () -> {
			try {
				purchases.updatePurchase(receipt.id(), edited);
				return "EDITED";
			} catch (InventoryPeriodClosedException expected) {
				return "PERIOD_CLOSED";
			}
		});

		var state = periods.period("2091-02");
		if (results.contains("CLOSED")) {
			assertThat(results).containsExactlyInAnyOrder("CLOSED", "PERIOD_CLOSED");
			assertThat(state.consumptionCost()).isEqualByComparingTo("77500");
			assertThat(purchases.purchase(receipt.id()).lines().getFirst().unitPrice()).isEqualByComparingTo("21000");
		} else {
			assertThat(results).containsExactlyInAnyOrder("EDITED", "COUNT_INVALIDATED");
			assertThat(state.status()).isNull();
			assertThat(state.consumptionCost()).isNull();
			assertThat(purchases.purchase(receipt.id()).lines().getFirst().unitPrice()).isEqualByComparingTo("22000");
		}
	}


	private void signIn() {
		SIGNED_IN.set(account);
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
	static class FutureClock {
		@Bean
		Clock inventoryConcurrencyClock() {
			return Clock.fixed(Instant.parse("2091-03-01T01:00:00Z"), ZoneOffset.UTC);
		}
	}
}
