package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class OperationsSeedApplierTest {
	private final CatalogSeedStore store = mock(CatalogSeedStore.class);

	private final CatalogSeedLoader loader = new CatalogSeedLoader();

	private final ValidatedCatalogSeed catalog = loader.load();

	private final OperationsSeed operations = loader.loadOperations();

	private final FoodCostSeed foodCost = loader.loadFoodCost(catalog);

	private final CatalogSeedApplier applier = new CatalogSeedApplier(store);


	@Test
	void freshApplyChecksAllBeforeWriting() {
		var result = applier.apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		var order = inOrder(store);
		order.verify(store).lockGuard();
		order.verify(store).findRun(catalog.family());
		order.verify(store).findRun("operations");
		order.verify(store).findRun("food-cost");
		order.verify(store).assertAccounts();
		order.verify(store).lockCatalog();
		order.verify(store).lockOperations();
		order.verify(store).lockFoodCost();
		order.verify(store).assertNoCollisions(catalog);
		order.verify(store).assertNoCollisions(operations);
		order.verify(store).assertNoCollisions(foodCost, catalog, true);
		order.verify(store).insertCatalog(catalog);
		order.verify(store).insertRun(catalog);
		order.verify(store).insertOperations(operations);
		order.verify(store).insertOperationsRun(operations);
		order.verify(store).insertFoodCost(foodCost);
		order.verify(store).insertFoodCostRun(foodCost);
	}


	@Test
	void existingCatalogOnlyAppliesOperationsAndFoodCost() {
		when(store.findRun(catalog.family())).thenReturn(
				Optional.of(new CatalogSeedStore.Run(catalog.version(), catalog.checksum(), catalog.counts())));
		var result = applier.apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		verify(store, never()).insertCatalog(any());
		verify(store).insertOperations(operations);
		verify(store).insertFoodCost(foodCost);
		verify(store).assertNoCollisions(foodCost, catalog, false);
	}


	@Test
	void existingCatalogAndOperationsApplyOnlyFoodCost() {
		when(store.findRun(catalog.family())).thenReturn(
				Optional.of(new CatalogSeedStore.Run(catalog.version(), catalog.checksum(), catalog.counts())));
		when(store.findRun("operations")).thenReturn(
				Optional.of(new CatalogSeedStore.Run(operations.version(), operations.checksum(), catalog.counts())));
		var result = applier.apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.APPLIED);
		verify(store).assertAccounts();
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertOperations(any());
		verify(store).insertFoodCost(foodCost);
	}


	@Test
	void matchingMarkersDoNotReadOrModifySeedRows() {
		when(store.findRun(catalog.family())).thenReturn(
				Optional.of(new CatalogSeedStore.Run(catalog.version(), catalog.checksum(), catalog.counts())));
		when(store.findRun("operations")).thenReturn(
				Optional.of(new CatalogSeedStore.Run(operations.version(), operations.checksum(), catalog.counts())));
		when(store.findRun("food-cost")).thenReturn(
				Optional.of(new CatalogSeedStore.Run(foodCost.version(), foodCost.checksum(), catalog.counts())));
		var result = applier.apply(catalog, operations, foodCost);
		assertThat(result.catalog()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.operations()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		assertThat(result.foodCost()).isEqualTo(CatalogSeedResult.Status.ALREADY_APPLIED);
		verify(store, never()).assertAccounts();
		verify(store, never()).insertOperations(any());
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertFoodCost(any());
	}


	@Test
	void conflictingOperationsMarkerStopsBeforeWrites() {
		when(store.findRun("operations")).thenReturn(
				Optional.of(new CatalogSeedStore.Run(operations.version(), "0".repeat(64), catalog.counts())));
		assertThatThrownBy(() -> applier.apply(catalog, operations, foodCost))
				.isInstanceOf(CatalogSeedConflictException.class).hasMessageContaining("CHECKSUM_CONFLICT");
		verify(store, never()).assertAccounts();
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertOperations(any());
		verify(store, never()).insertFoodCost(any());
	}


	@Test
	void conflictingFoodCostMarkerStopsBeforeWrites() {
		when(store.findRun("food-cost")).thenReturn(
				Optional.of(new CatalogSeedStore.Run(foodCost.version(), "0".repeat(64), catalog.counts())));
		assertThatThrownBy(() -> applier.apply(catalog, operations, foodCost))
				.isInstanceOf(CatalogSeedConflictException.class).hasMessageContaining("CHECKSUM_CONFLICT");
		verify(store, never()).assertAccounts();
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertOperations(any());
		verify(store, never()).insertFoodCost(any());
	}


	@Test
	void accountFailureStopsBeforeAnySeedWrites() {
		doThrow(new CatalogSeedConflictException(CatalogSeedConflictException.Reason.ACCOUNT_PREFLIGHT_FAILED))
				.when(store).assertAccounts();
		assertThatThrownBy(() -> applier.apply(catalog, operations, foodCost))
				.isInstanceOf(CatalogSeedConflictException.class);
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertOperations(any());
		verify(store, never()).insertFoodCost(any());
	}


	@Test
	void operationsCollisionStopsBeforeCatalogWrites() {
		doThrow(new CatalogSeedConflictException(CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT))
				.when(store).assertNoCollisions(operations);
		assertThatThrownBy(() -> applier.apply(catalog, operations, foodCost))
				.isInstanceOf(CatalogSeedConflictException.class);
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertOperations(any());
		verify(store, never()).insertFoodCost(any());
	}


	@Test
	void foodCostCollisionStopsBeforeAnySeedWrites() {
		doThrow(new CatalogSeedConflictException(CatalogSeedConflictException.Reason.EXISTING_FOOD_COST_CONFLICT))
				.when(store).assertNoCollisions(foodCost, catalog, true);
		assertThatThrownBy(() -> applier.apply(catalog, operations, foodCost))
				.isInstanceOf(CatalogSeedConflictException.class);
		verify(store, never()).insertCatalog(any());
		verify(store, never()).insertOperations(any());
		verify(store, never()).insertFoodCost(any());
		verify(store, never()).insertFoodCostRun(any());
	}
}
