package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class CatalogSeedConcurrencyIT {
	private final ValidatedCatalogSeed seed = new CatalogSeedLoader().load();

	private final OperationsSeed operations = new CatalogSeedLoader().loadOperations();

	private final FoodCostSeed foodCost = new CatalogSeedLoader().loadFoodCost(seed);

	@Test
	void twoSeparateTransactionsApplyExactlyOnce() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			var applier = db.applier();
			var executor = Executors.newFixedThreadPool(2);
			var ready = new CountDownLatch(2);
			var start = new CountDownLatch(1);
			try (var blocker = db.transaction()) {
				try (var statement = blocker.createStatement()) {
					statement.execute("SELECT id FROM catalog_seed_guard WHERE id = 1 FOR UPDATE");
				}
				var first = executor.submit(() -> {
					ready.countDown();
					assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
					return applier.apply(seed, operations, foodCost);
				});
				var second = executor.submit(() -> {
					ready.countDown();
					assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
					return applier.apply(seed, operations, foodCost);
				});
				assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
				start.countDown();
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(blocker), 2);
				assertThat(first.isDone()).isFalse();
				assertThat(second.isDone()).isFalse();
				blocker.commit();
				var firstResult = first.get(30, TimeUnit.SECONDS);
				var secondResult = second.get(30, TimeUnit.SECONDS);
				assertThat(java.util.List.of(firstResult.catalog(), secondResult.catalog())).containsExactlyInAnyOrder(
						CatalogSeedResult.Status.APPLIED, CatalogSeedResult.Status.ALREADY_APPLIED);
				assertThat(java.util.List.of(firstResult.operations(), secondResult.operations()))
						.containsExactlyInAnyOrder(CatalogSeedResult.Status.APPLIED,
								CatalogSeedResult.Status.ALREADY_APPLIED);
				assertThat(java.util.List.of(firstResult.foodCost(), secondResult.foodCost()))
						.containsExactlyInAnyOrder(CatalogSeedResult.Status.APPLIED,
								CatalogSeedResult.Status.ALREADY_APPLIED);
				db.assertCatalogCounts(seed);
				assertThat(db.count("equipment_types")).isEqualTo(operations.equipment().size());
				assertThat(db.count("staff")).isEqualTo(operations.staff().size());
				assertThat(db.count("services")).isEqualTo(operations.services().size());
				assertThat(db.jdbc.queryForObject("""
						SELECT count(*) FROM (SELECT dish_id, ingredient_id FROM recipe_lines
						GROUP BY dish_id, ingredient_id HAVING count(*) > 1) duplicates
						""", Long.class)).isZero();
			} finally {
				start.countDown();
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}


	@Test
	void managerInsertBlocksSeedThenCommittedCanonicalCollisionIsDetected() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			var applier = db.applier();
			var executor = Executors.newSingleThreadExecutor();
			try (var manager = db.transaction()) {
				try (var insert = manager.prepareStatement(
						"INSERT INTO ingredients (id, name, standard_unit, current_price, active) VALUES (?, ?, 'g', 1, true)")) {
					insert.setObject(1, UUID.randomUUID());
					insert.setString(2, seed.ingredients().getFirst().name());
					insert.executeUpdate();
				}
				var started = new CountDownLatch(1);
				var application = executor.submit(() -> {
					started.countDown();
					return applier.apply(seed, operations, foodCost);
				});
				assertThat(started.await(5, TimeUnit.SECONDS)).isTrue();
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(manager));
				assertThat(application.isDone()).isFalse();
				manager.commit();
				assertThatThrownBy(() -> application.get(20, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
						.hasCauseInstanceOf(CatalogSeedConflictException.class)
						.satisfies(error -> assertThat(((CatalogSeedConflictException) error.getCause()).reason())
								.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_CATALOG_CONFLICT));
				assertThat(db.count("ingredients")).isEqualTo(1);
				for (var table : java.util.List.of("dish_categories", "dishes", "recipe_lines", "catalog_seed_runs")) {
					assertThat(db.count(table)).isZero();
				}
			} finally {
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}


	@Test
	void lockTimeoutIsBoundedAndRollsBackWithoutPartialRows() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			var applier = db.applier();
			var executor = Executors.newSingleThreadExecutor();
			try (var manager = db.transaction()) {
				try (var statement = manager.createStatement()) {
					statement.execute("LOCK TABLE recipe_lines IN ROW EXCLUSIVE MODE");
				}
				long started = System.nanoTime();
				var application = executor.submit(() -> applier.apply(seed, operations, foodCost));
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(manager));
				assertThatThrownBy(() -> application.get(20, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
						.satisfies(error -> {
							Throwable root = error;
							while (root.getCause() != null) {
								root = root.getCause();
							}
							assertThat(root).isInstanceOf(SQLException.class);
							assertThat(((SQLException) root).getSQLState()).isEqualTo("55P03");
						});
				assertThat(Duration.ofNanos(System.nanoTime() - started)).isBetween(Duration.ofSeconds(9),
						Duration.ofSeconds(20));
				manager.rollback();
				db.assertEmptyCatalog();
				assertThat(applier.apply(seed, operations, foodCost).catalog())
						.isEqualTo(CatalogSeedResult.Status.APPLIED);
				db.assertCatalogCounts(seed);
			} finally {
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}
}
