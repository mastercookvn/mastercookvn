package mastercookvn.mastercookvn.inventory;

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

		assertThat(created).extracting(IngredientPurchaseView::code)
				.containsExactlyInAnyOrder("PN-209102-0001", "PN-209102-0002");
		assertThat(jdbc.queryForObject("select count(*) from inventory_periods where month = date '2091-02-01'",
				Long.class)).isEqualTo(1);
	}


	@Test
	void scheduledAndOnDemandRunsCreateOneBatch() throws Exception {
		signIn();
		purchases.createPurchase(UUID.randomUUID(), purchase("2091-02-20T09:00:00+07:00"));

		List<PriceProposalBatchView> batches = runTogether(
				() -> proposals.ensureCurrent(PriceProposalSource.SCHEDULED),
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
		return new IngredientPurchaseInput(OffsetDateTime.parse(at), SUPPLIER, null, null,
				List.of(new IngredientPurchaseLineInput(ingredient, "kg", new BigDecimal("5"), new BigDecimal("21000"))));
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
