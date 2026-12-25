package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OperationsSeedConcurrencyIT {
	private static final UUID CUSTOMER = UUID.fromString("4a923c71-b658-4e8d-9f20-167a8c3d502e");

	private final ValidatedCatalogSeed catalog = new CatalogSeedLoader().load();

	private final OperationsSeed operations = new CatalogSeedLoader().loadOperations();

	private final FoodCostSeed foodCost = new CatalogSeedLoader().loadFoodCost(catalog);

	@ParameterizedTest
	@ValueSource(strings = {"equipment", "staff", "service", "account"})
	void committedCompetingInsertIsDetectedBeforeSeedWrites(String kind) throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			var applier = db.applier();
			var executor = Executors.newSingleThreadExecutor();
			try (var writer = db.transaction()) {
				insertCollision(writer, kind);
				var apply = executor.submit(() -> applier.apply(catalog, operations, foodCost));
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(writer));
				assertThat(apply.isDone()).isFalse();
				writer.commit();
				assertThatThrownBy(() -> apply.get(20, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
						.hasCauseInstanceOf(CatalogSeedConflictException.class)
						.satisfies(error -> assertThat(((CatalogSeedConflictException) error.getCause()).reason())
								.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT));
				db.assertEmptyCatalog();
				assertThat(db.count("equipment_types")).isEqualTo(kind.equals("equipment") ? 1 : 0);
				assertThat(db.count("staff")).isEqualTo(kind.equals("staff") ? 1 : 0);
				assertThat(db.count("services")).isEqualTo(kind.equals("service") ? 1 : 0);
			} finally {
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}


	@ParameterizedTest
	@ValueSource(strings = {"status", "role"})
	void committedAccountChangesAreSeenByPreflight(String change) throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			var applier = db.applier();
			var executor = Executors.newSingleThreadExecutor();
			try (var writer = db.transaction()) {
				changeAccount(writer, change);
				var apply = executor.submit(() -> applier.apply(catalog, operations, foodCost));
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(writer));
				assertThat(apply.isDone()).isFalse();
				writer.commit();
				assertThatThrownBy(() -> apply.get(20, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
						.hasCauseInstanceOf(CatalogSeedConflictException.class)
						.satisfies(error -> assertThat(((CatalogSeedConflictException) error.getCause()).reason())
								.isEqualTo(CatalogSeedConflictException.Reason.ACCOUNT_PREFLIGHT_FAILED));
				db.assertEmptyCatalog();
				for (var table : List.of("equipment_types", "staff", "services")) {
					assertThat(db.count(table)).isZero();
				}
			} finally {
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}


	@ParameterizedTest
	@ValueSource(strings = {"status", "role", "account"})
	void accountWritesWaitUntilSeedTransactionCompletes(String change) throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate(null);
			db.insertExpectedAccounts();
			var applier = db.applier();
			var executor = Executors.newFixedThreadPool(2);
			try (var blocker = db.transaction()) {
				try (var statement = blocker.createStatement()) {
					statement.execute("LOCK TABLE recipe_lines IN ROW EXCLUSIVE MODE");
				}
				var apply = executor.submit(() -> applier.apply(catalog, operations, foodCost));
				db.awaitBlockedBy(CatalogSeedTestDatabase.pid(blocker));
				var seedPid = db.jdbc.queryForObject("""
						SELECT pid FROM pg_locks WHERE relation = 'accounts'::regclass
						AND mode = 'ExclusiveLock' AND granted
						""", Integer.class);
				assertThat(seedPid).isNotNull();
				var write = executor.submit(() -> {
					try (var writer = db.transaction()) {
						if (change.equals("account")) {
							insertCollision(writer, change);
						} else {
							changeAccount(writer, change);
						}
						writer.commit();
					}
					return true;
				});
				db.awaitBlockedBy(seedPid);
				assertThat(write.isDone()).isFalse();
				blocker.commit();
				var result = apply.get(30, TimeUnit.SECONDS);
				assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.APPLIED);
				assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
				assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
				assertThat(write.get(20, TimeUnit.SECONDS)).isTrue();
				db.assertCatalogCounts(catalog);
			} finally {
				executor.shutdownNow();
				assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
			}
		}
	}


	private void changeAccount(Connection connection, String change) throws Exception {
		String sql = change.equals("status")
				? "UPDATE accounts SET status = 'LOCKED' WHERE id = ?"
				: "UPDATE account_roles SET role_id = (SELECT id FROM roles WHERE code = 'CONSULTANT') WHERE account_id = ?";
		try (var statement = connection.prepareStatement(sql)) {
			statement.setObject(1, CUSTOMER);
			assertThat(statement.executeUpdate()).isEqualTo(1);
		}
	}


	private void insertCollision(Connection connection, String kind) throws Exception {
		String sql = switch (kind) {
			case "equipment" -> """
					INSERT INTO equipment_types (id, name, unit, basis, rate, reserve, minimum, compensation,
					owned, ready, in_use, damaged, active) VALUES (?, ?, 'piece', 'MEAL', 1, 0, 0, 0, 0, 0, 0, 0, true)
					""";
			case "staff" ->
				"INSERT INTO staff (id, name, phone, type, position, status) VALUES (?, ?, '0999999998', 'PERMANENT', 'COOK', 'ACTIVE')";
			case "service" ->
				"INSERT INTO services (id, name, unit, unit_price, active) VALUES (?, ?, 'piece', 1, true)";
			case "account" ->
				"INSERT INTO accounts (id, phone, password_hash, display_name, status) VALUES (?, ?, 'test-only', 'Fixture', 'ACTIVE')";
			default -> throw new AssertionError(kind);
		};
		String value = switch (kind) {
			case "equipment" -> operations.equipment().getFirst().name();
			case "staff" -> operations.staff().getFirst().name();
			case "service" -> operations.services().getFirst().name();
			case "account" -> operations.staff().getFirst().phone();
			default -> throw new AssertionError(kind);
		};
		try (var statement = connection.prepareStatement(sql)) {
			statement.setObject(1, UUID.randomUUID());
			statement.setString(2, value);
			assertThat(statement.executeUpdate()).isEqualTo(1);
		}
	}
}
