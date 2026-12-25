package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.PreparedStatement;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class FoodCostSeedConcurrencyIT {
	private final CatalogSeedLoader loader = new CatalogSeedLoader();

	private final ValidatedCatalogSeed catalog = loader.load();

	private final OperationsSeed operations = loader.loadOperations();

	private final FoodCostSeed foodCost = loader.loadFoodCost(catalog);


	@Test
	void committedCompetingCustomerIsDetectedBeforeFoodCostWrites() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			seedCatalogAndOperationsOnly(db);
			var applier = db.applier();
			var executor = Executors.newSingleThreadExecutor();
			try (var writer = db.transaction()) {
				try (PreparedStatement insert = writer.prepareStatement(
						"INSERT INTO customers (id, name, phone) VALUES (?, 'Competing customer', ?)")) {
					insert.setObject(1, UUID.randomUUID());
					insert.setString(2, foodCost.customer().phone());
					assertThat(insert.executeUpdate()).isEqualTo(1);
				}
				var apply = executor.submit(() -> applier.apply(catalog, operations, foodCost));
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(writer));
				assertThat(apply.isDone()).isFalse();
				writer.commit();
				assertThatThrownBy(() -> apply.get(20, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
						.hasCauseInstanceOf(CatalogSeedConflictException.class)
						.satisfies(error -> assertThat(((CatalogSeedConflictException) error.getCause()).reason())
								.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_FOOD_COST_CONFLICT));
				assertThat(db.count("customers")).isEqualTo(1);
				assertThat(db.jdbc.queryForObject("SELECT count(*) FROM catalog_seed_runs WHERE family = 'food-cost'",
						Integer.class)).isZero();
				assertThat(db.count("inventory_periods")).isZero();
				assertThat(db.count("ingredient_purchases")).isZero();
			} finally {
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}


	private void seedCatalogAndOperationsOnly(CatalogSeedTestDatabase db) {
		var store = new CatalogSeedStore(db.jdbc);
		new TransactionTemplate(new JdbcTransactionManager(db.dataSource)).executeWithoutResult(status -> {
			store.lockGuard();
			store.lockCatalog();
			store.lockOperations();
			store.assertNoCollisions(catalog);
			store.assertNoCollisions(operations);
			store.insertCatalog(catalog);
			store.insertRun(catalog);
			store.insertOperations(operations);
			store.insertOperationsRun(operations);
		});
	}
}
