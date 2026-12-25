package mastercookvn.mastercookvn.catalog.seed;

import java.util.Optional;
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
		return apply(dataset, operations, foodCost, CatalogSeedSelection.all());
	}


	@Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, timeout = 60)
	public ApplyResult apply(ValidatedCatalogSeed dataset, OperationsSeed operations, FoodCostSeed foodCost,
			CatalogSeedSelection selection) {
		if (!selection.includesAnyBase()) {
			return ApplyResult.skipped();
		}
		store.lockGuard();
		var runs = findRuns(dataset);
		var datasets = new Datasets(dataset, operations, foodCost);
		checkSelectedMarkers(selection, runs, datasets);
		var missing = missing(selection, runs);
		requireDependencies(selection, runs, missing);
		if (missing.any()) {
			store.assertAccounts();
			prepare(datasets, missing);
		}
		return statuses(selection, runs);
	}


	private Runs findRuns(ValidatedCatalogSeed dataset) {
		return new Runs(store.findRun(dataset.family()), store.findRun("operations"), store.findRun("food-cost"),
				store.findRun("showcase"));
	}


	private void checkSelectedMarkers(CatalogSeedSelection selection, Runs runs, Datasets datasets) {
		if (selection.includes(CatalogSeedSelection.Part.CATALOG)) {
			checkMarker(runs.catalog(), datasets.catalog().version(), datasets.catalog().checksum());
		}
		if (selection.includes(CatalogSeedSelection.Part.OPERATIONS)) {
			checkMarker(runs.operations(), datasets.operations().version(), datasets.operations().checksum());
		}
		if (selection.includes(CatalogSeedSelection.Part.FOOD_COST)) {
			checkMarker(runs.foodCost(), datasets.foodCost().version(), datasets.foodCost().checksum());
		}
	}


	private Missing missing(CatalogSeedSelection selection, Runs runs) {
		return new Missing(selection.includes(CatalogSeedSelection.Part.CATALOG) && runs.catalog().isEmpty(),
				selection.includes(CatalogSeedSelection.Part.OPERATIONS) && runs.operations().isEmpty(),
				selection.includes(CatalogSeedSelection.Part.FOOD_COST) && runs.foodCost().isEmpty());
	}


	private void requireDependencies(CatalogSeedSelection selection, Runs runs, Missing missing) {
		if (missing.foodCost() && !missing.catalog() && runs.catalog().isEmpty()) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.MISSING_DEPENDENCY);
		}
		requireShowcaseBases(selection, runs, missing);
	}


	private void requireShowcaseBases(CatalogSeedSelection selection, Runs runs, Missing missing) {
		if (!selection.includes(CatalogSeedSelection.Part.SHOWCASE) || runs.showcase().isPresent()) {
			return;
		}
		var catalogUnavailable = runs.catalog().isEmpty() && !missing.catalog();
		var operationsUnavailable = runs.operations().isEmpty() && !missing.operations();
		if (catalogUnavailable || operationsUnavailable) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.MISSING_DEPENDENCY);
		}
	}


	private ApplyResult statuses(CatalogSeedSelection selection, Runs runs) {
		return new ApplyResult(status(selection.includes(CatalogSeedSelection.Part.CATALOG), runs.catalog()),
				status(selection.includes(CatalogSeedSelection.Part.OPERATIONS), runs.operations()),
				status(selection.includes(CatalogSeedSelection.Part.FOOD_COST), runs.foodCost()));
	}


	private CatalogSeedResult.Status status(boolean selected, Optional<CatalogSeedStore.Run> run) {
		if (!selected) {
			return CatalogSeedResult.Status.SKIPPED;
		}
		return run.isEmpty() ? CatalogSeedResult.Status.APPLIED : CatalogSeedResult.Status.ALREADY_APPLIED;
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
		store.assertBaseDatasets();
		store.assertAccounts();
		store.lockShowcase();
		store.assertNoCollisions(showcase);
		store.insertShowcase(showcase);
		return CatalogSeedResult.Status.APPLIED;
	}


	private void prepare(Datasets datasets, Missing missing) {
		lockMissing(missing);
		assertMissingCollisions(datasets.catalog(), datasets.operations(), datasets.foodCost(), missing);
		insertMissing(datasets.catalog(), datasets.operations(), datasets.foodCost(), missing);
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


	private void checkMarker(Optional<CatalogSeedStore.Run> run, String version, String checksum) {
		if (run.isPresent() && !run.get().version().equals(version)) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.UPGRADE_UNSUPPORTED);
		}
		if (run.isPresent() && !run.get().checksum().equals(checksum)) {
			throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.CHECKSUM_CONFLICT);
		}
	}

	public record ApplyResult(CatalogSeedResult.Status catalog, CatalogSeedResult.Status operations,
			CatalogSeedResult.Status foodCost) {

		public static ApplyResult skipped() {
			return new ApplyResult(CatalogSeedResult.Status.SKIPPED, CatalogSeedResult.Status.SKIPPED,
					CatalogSeedResult.Status.SKIPPED);
		}
	}

	private record Runs(Optional<CatalogSeedStore.Run> catalog, Optional<CatalogSeedStore.Run> operations,
			Optional<CatalogSeedStore.Run> foodCost, Optional<CatalogSeedStore.Run> showcase) {
	}

	private record Datasets(ValidatedCatalogSeed catalog, OperationsSeed operations, FoodCostSeed foodCost) {
	}

	private record Missing(boolean catalog, boolean operations, boolean foodCost) {
		boolean any() {
			return catalog || operations || foodCost;
		}
	}
}
