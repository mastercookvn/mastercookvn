package mastercookvn.mastercookvn.catalog.seed;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("seed-catalog")
@ConditionalOnProperty(prefix = "app.seed.catalog", name = "apply", havingValue = "true")
public class CatalogSeedApplier {
	private final CatalogSeedStore store;

	public CatalogSeedApplier(CatalogSeedStore store) {
		this.store = store;
	}


	@Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, timeout = 60)
	public ApplyResult apply(ValidatedCatalogSeed dataset, OperationsSeed operations, FoodCostSeed foodCost) {
		store.lockGuard();
		var catalogRun = store.findRun(dataset.family());
		var operationsRun = store.findRun("operations");
		var foodCostRun = store.findRun("food-cost");
		checkMarker(catalogRun, dataset.version(), dataset.checksum());
		checkMarker(operationsRun, operations.version(), operations.checksum());
		checkMarker(foodCostRun, foodCost.version(), foodCost.checksum());
		if (catalogRun.isEmpty() || operationsRun.isEmpty() || foodCostRun.isEmpty()) {
			store.assertAccounts();
		}
		prepare(dataset, operations, foodCost,
				new Missing(catalogRun.isEmpty(), operationsRun.isEmpty(), foodCostRun.isEmpty()));
		return new ApplyResult(
				catalogRun.isEmpty() ? CatalogSeedResult.Status.APPLIED : CatalogSeedResult.Status.ALREADY_APPLIED,
				operationsRun.isEmpty() ? CatalogSeedResult.Status.APPLIED : CatalogSeedResult.Status.ALREADY_APPLIED,
				foodCostRun.isEmpty() ? CatalogSeedResult.Status.APPLIED : CatalogSeedResult.Status.ALREADY_APPLIED);
	}


	/**
	 * Runs in its own transaction, after the datasets it refers to are in place.
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, timeout = 60)
	public CatalogSeedResult.Status applyShowcase(ShowcaseSeed showcase) {
		store.lockGuard();
		var run = store.findRun("showcase");
		checkMarker(run, showcase.version(), showcase.checksum());
		if (run.isPresent()) {
			return CatalogSeedResult.Status.ALREADY_APPLIED;
		}
		store.assertAccounts();
		store.lockShowcase();
		store.assertNoCollisions(showcase);
		store.insertShowcase(showcase);
		return CatalogSeedResult.Status.APPLIED;
	}


	private void prepare(ValidatedCatalogSeed dataset, OperationsSeed operations, FoodCostSeed foodCost,
			Missing missing) {
		lockMissing(missing);
		assertMissingCollisions(dataset, operations, foodCost, missing);
		insertMissing(dataset, operations, foodCost, missing);
	}


	private void lockMissing(Missing missing) {
		if (missing.catalog()) {
			store.lockCatalog();
		}
		if (missing.operations()) {
			store.lockOperations();
		}
		if (missing.foodCost()) {
			store.lockFoodCost();
		}
	}


	private void assertMissingCollisions(ValidatedCatalogSeed dataset, OperationsSeed operations, FoodCostSeed foodCost,
			Missing missing) {
		if (missing.catalog()) {
			store.assertNoCollisions(dataset);
		}
		if (missing.operations()) {
			store.assertNoCollisions(operations);
		}
		if (missing.foodCost()) {
			store.assertNoCollisions(foodCost, dataset, missing.catalog());
		}
	}


	private void insertMissing(ValidatedCatalogSeed dataset, OperationsSeed operations, FoodCostSeed foodCost,
			Missing missing) {
		if (missing.catalog()) {
			store.insertCatalog(dataset);
			store.insertRun(dataset);
		}
		if (missing.operations()) {
			store.insertOperations(operations);
			store.insertOperationsRun(operations);
		}
		if (missing.foodCost()) {
			store.insertFoodCost(foodCost);
			store.insertFoodCostRun(foodCost);
		}
	}


	private void checkMarker(java.util.Optional<CatalogSeedStore.Run> run, String version, String checksum) {
		if (run.isPresent() && !run.get().version().equals(version)) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.UPGRADE_UNSUPPORTED);
		}
		if (run.isPresent() && !run.get().checksum().equals(checksum)) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.CHECKSUM_CONFLICT);
		}
	}

	public record ApplyResult(CatalogSeedResult.Status catalog, CatalogSeedResult.Status operations,
			CatalogSeedResult.Status foodCost) {
	}

	private record Missing(boolean catalog, boolean operations, boolean foodCost) {
	}
}
