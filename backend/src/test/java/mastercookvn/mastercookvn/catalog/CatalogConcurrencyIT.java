package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("integration-test")
class CatalogConcurrencyIT {
	private static final long BLOCKED_CHECK_MILLIS = 500;

	@Autowired
	private CatalogService catalog;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private JdbcTemplate jdbc;

	private final ExecutorService executor = Executors.newFixedThreadPool(2);

	private final List<UUID> categoryIds = new ArrayList<>();

	private final List<UUID> dishIds = new ArrayList<>();

	private final List<UUID> menuSetIds = new ArrayList<>();

	private final List<UUID> ingredientIds = new ArrayList<>();

	@BeforeEach
	void signInAsManager() {
		signInAsManagerOnCurrentThread();
	}


	@AfterEach
	void cleanUp() throws InterruptedException {
		executor.shutdownNow();
		executor.awaitTermination(10, TimeUnit.SECONDS);
		menuSetIds.forEach(id -> jdbc.update("delete from menu_set_dishes where menu_set_id = ?", id));
		dishIds.forEach(id -> jdbc.update("delete from recipe_lines where dish_id = ?", id));
		menuSetIds.forEach(id -> jdbc.update("delete from menu_sets where id = ?", id));
		dishIds.forEach(id -> jdbc.update("delete from dishes where id = ?", id));
		ingredientIds.forEach(id -> jdbc.update("delete from ingredients where id = ?", id));
		categoryIds.forEach(id -> jdbc.update("delete from dish_categories where id = ?", id));
		SecurityContextHolder.clearContext();
	}


	@Test
	void concurrentRecipeReplacementsRunOneAfterAnotherInsteadOfMerging() throws Exception {
		DishView dish = createDish("ITLOCK Lẩu gà");
		IngredientView chicken = createIngredient("ITLOCK Gà ta");
		IngredientView salt = createIngredient("ITLOCK Muối");
		CountDownLatch firstHoldsLock = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);

		Future<?> first = executor.submit(() -> inTransaction(() -> {
			catalog.updateRecipe(dish.id(),
					new RecipeInput(List.of(new RecipeLineInput(chicken.id(), new BigDecimal("2")))));
			firstHoldsLock.countDown();
			await(releaseFirst);
			return null;
		}));
		assertThat(firstHoldsLock.await(10, TimeUnit.SECONDS)).isTrue();
		Future<?> second = executor.submit(() -> inTransaction(() -> catalog.updateRecipe(dish.id(),
				new RecipeInput(List.of(new RecipeLineInput(salt.id(), new BigDecimal("0.1")))))));

		Thread.sleep(BLOCKED_CHECK_MILLIS);
		assertThat(second.isDone()).as("second replacement waits for the first one").isFalse();
		releaseFirst.countDown();
		first.get(10, TimeUnit.SECONDS);
		second.get(10, TimeUnit.SECONDS);

		assertThat(catalog.recipe(dish.id()).lines()).extracting(RecipeLineView::ingredientId)
				.containsExactly(salt.id());
	}


	@Test
	void concurrentMenuSetReplacementsRunOneAfterAnotherInsteadOfMerging() throws Exception {
		DishView chicken = createDish("ITLOCK Gà hấp");
		DishView salad = createDish("ITLOCK Gỏi ngó sen");
		MenuSetView menuSet = catalog.createMenuSet(new MenuSetInput("ITLOCK Set", null, List.of(chicken.id()), true));
		menuSetIds.add(menuSet.id());
		CountDownLatch firstHoldsLock = new CountDownLatch(1);
		CountDownLatch releaseFirst = new CountDownLatch(1);

		Future<?> first = executor.submit(() -> inTransaction(() -> {
			catalog.updateMenuSet(menuSet.id(),
					new MenuSetInput("ITLOCK Set", null, List.of(chicken.id(), salad.id()), true));
			firstHoldsLock.countDown();
			await(releaseFirst);
			return null;
		}));
		assertThat(firstHoldsLock.await(10, TimeUnit.SECONDS)).isTrue();
		Future<?> second = executor.submit(() -> inTransaction(() -> catalog.updateMenuSet(menuSet.id(),
				new MenuSetInput("ITLOCK Set", null, List.of(salad.id()), true))));

		Thread.sleep(BLOCKED_CHECK_MILLIS);
		assertThat(second.isDone()).as("second replacement waits for the first one").isFalse();
		releaseFirst.countDown();
		first.get(10, TimeUnit.SECONDS);
		second.get(10, TimeUnit.SECONDS);

		assertThat(catalog.menuSet(menuSet.id()).dishes()).extracting(DishView::id).containsExactly(salad.id());
	}


	private DishView createDish(String name) {
		if (categoryIds.isEmpty()) {
			categoryIds.add(catalog.createCategory(new CategoryInput("ITLOCK món", 1, true)).id());
		}
		DishView dish = catalog.createDish(DishInput.builder().categoryId(categoryIds.getFirst()).name(name)
				.standardPrice(new BigDecimal("300000")).available(true).build());
		dishIds.add(dish.id());
		return dish;
	}


	private IngredientView createIngredient(String name) {
		IngredientView ingredient = catalog
				.createIngredient(new IngredientInput(name, "kg", new BigDecimal("35000"), true));
		ingredientIds.add(ingredient.id());
		return ingredient;
	}


	private <T> T inTransaction(Supplier<T> work) {
		signInAsManagerOnCurrentThread();
		try {
			return new TransactionTemplate(transactionManager).execute(status -> work.get());
		} finally {
			SecurityContextHolder.clearContext();
		}
	}


	private static void await(CountDownLatch latch) {
		try {
			if (!latch.await(10, TimeUnit.SECONDS)) {
				throw new IllegalStateException("Timed out waiting for the test to release the transaction");
			}
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(interrupted);
		}
	}


	private static void signInAsManagerOnCurrentThread() {
		SecurityContextHolder.getContext()
				.setAuthentication(new TestingAuthenticationToken("manager", null, "ROLE_BRANCH_MANAGER"));
	}
}
