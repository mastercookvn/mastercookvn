package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.application.InvalidSortException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
class CatalogServiceIT {
	private static final PageQuery DEFAULT_PAGE = new PageQuery(null, null, null);

	@Autowired
	private CatalogService catalog;

	@PersistenceContext
	private EntityManager entityManager;

	@BeforeEach
	void signInAsManager() {
		signInAs("ROLE_BRANCH_MANAGER");
	}


	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void managesDishesAndMenuSetsAgainstPostgres() {
		CategoryView category = catalog.createCategory(new CategoryInput("ITCAT món chính", 1, true));
		DishView chicken = catalog.createDish(
				new DishInput(category.id(), "ITCAT Gà hấp lá chanh", null, null, new BigDecimal("450000"), true));
		DishView salad = catalog.createDish(
				new DishInput(category.id(), "ITCAT Gỏi ngó sen 100%", null, null, new BigDecimal("300000"), true));
		MenuSetView created = catalog
				.createMenuSet(new MenuSetInput("ITCAT Tiệc cưới A", null, List.of(salad.id(), chicken.id()), true));
		flushAndClear();

		MenuSetView stored = catalog.menuSet(created.id());
		assertThat(stored.standardPrice()).isEqualByComparingTo("750000");
		assertThat(stored.dishes()).extracting(DishView::id).containsExactly(salad.id(), chicken.id());

		DishView stopped = catalog.updateDish(chicken.id(),
				new DishInput(category.id(), "ITCAT Gà hấp lá chanh", null, null, new BigDecimal("450000"), false));
		assertThat(stopped.affectedMenuSets())
				.containsExactly(new MenuSetReference(created.id(), "ITCAT Tiệc cưới A", false));
		flushAndClear();
		assertThat(catalog.menuSet(created.id()).available()).isFalse();

		assertThatThrownBy(() -> catalog.updateMenuSet(created.id(),
				new MenuSetInput("ITCAT Tiệc cưới A", null, List.of(salad.id(), chicken.id()), true)))
				.isInstanceOf(MenuSetHasUnavailableDishException.class);
		catalog.updateMenuSet(created.id(), new MenuSetInput("ITCAT Tiệc cưới A", null, List.of(salad.id()), true));
		flushAndClear();

		assertThat(catalog.menuSet(created.id()).dishes()).extracting(DishView::id).containsExactly(salad.id());
		assertThat(catalog.dishes("100%", null, null, DEFAULT_PAGE).items()).extracting(DishView::id)
				.containsExactly(salad.id());
		assertThat(catalog.dishes("itcat gà", category.id(), false, DEFAULT_PAGE).items()).extracting(DishView::id)
				.containsExactly(chicken.id());

		signInAs("ROLE_CUSTOMER");
		assertThat(catalog.dishes("ITCAT ", null, null, DEFAULT_PAGE).items()).extracting(DishView::id)
				.containsExactly(salad.id());
	}


	@Test
	void replacesRecipesAndListsAffectedDishesAgainstPostgres() {
		CategoryView category = catalog.createCategory(new CategoryInput("ITCAT lẩu", 2, true));
		DishView hotpot = catalog
				.createDish(new DishInput(category.id(), "ITCAT Lẩu gà", null, null, new BigDecimal("650000"), true));
		IngredientView chicken = catalog
				.createIngredient(new IngredientInput("ITCAT Gà ta", "kg", new BigDecimal("35000"), true));
		IngredientView lemongrass = catalog
				.createIngredient(new IngredientInput("ITCAT Sả", "kg", new BigDecimal("20002"), true));

		catalog.updateRecipe(hotpot.id(),
				new RecipeInput(List.of(new RecipeLineInput(chicken.id(), new BigDecimal("2")))));
		flushAndClear();
		catalog.updateRecipe(hotpot.id(),
				new RecipeInput(List.of(new RecipeLineInput(chicken.id(), new BigDecimal("1.5")),
						new RecipeLineInput(lemongrass.id(), new BigDecimal("0.25")))));
		flushAndClear();

		RecipeView recipe = catalog.recipe(hotpot.id());
		assertThat(recipe.lines()).extracting(RecipeLineView::ingredientId).containsExactly(chicken.id(),
				lemongrass.id());
		assertThat(recipe.estimatedCost()).isEqualByComparingTo("57501");
		assertThat(recipe.suggestedPrice()).isEqualByComparingTo("164500");

		catalog.updateIngredient(chicken.id(), new IngredientInput("ITCAT Gà ta", "kg", new BigDecimal("40000"), true));
		flushAndClear();

		var affected = catalog.affectedDishes(chicken.id(), DEFAULT_PAGE);
		assertThat(affected.items()).extracting(RecipeView::dishId).containsExactly(hotpot.id());
		assertThat(affected.items().getFirst().suggestedPrice()).isEqualByComparingTo("185500");
		assertThat(affected.items().getFirst().currentSellingPrice()).isEqualByComparingTo("650000");
	}


	@Test
	void stoppingCategoryHidesItsDishesAndSwitchesOffTheirMenuSets() {
		CategoryView desserts = catalog.createCategory(new CategoryInput("ITCAT tráng miệng", 5, true));
		CategoryView drinks = catalog.createCategory(new CategoryInput("ITCAT đồ uống", 6, true));
		DishView pudding = catalog.createDish(
				new DishInput(desserts.id(), "ITCAT Chè hạt sen", null, null, new BigDecimal("120000"), true));
		DishView tea = catalog
				.createDish(new DishInput(drinks.id(), "ITCAT Trà đá", null, null, new BigDecimal("20000"), true));
		MenuSetView withPudding = catalog
				.createMenuSet(new MenuSetInput("ITCAT Set có chè", null, List.of(pudding.id(), tea.id()), true));
		MenuSetView teaOnly = catalog.createMenuSet(new MenuSetInput("ITCAT Set trà", null, List.of(tea.id()), true));
		flushAndClear();

		catalog.updateCategory(desserts.id(), new CategoryInput("ITCAT tráng miệng", 5, false));
		flushAndClear();

		assertThat(catalog.menuSet(withPudding.id()).available()).isFalse();
		assertThat(catalog.menuSet(teaOnly.id()).available()).isTrue();
		assertThatThrownBy(() -> catalog.createDish(
				new DishInput(desserts.id(), "ITCAT Chè khúc bạch", null, null, new BigDecimal("150000"), true)))
				.isInstanceOf(InactiveDishCategoryException.class);
		assertThatThrownBy(() -> catalog.updateMenuSet(teaOnly.id(),
				new MenuSetInput("ITCAT Set trà", null, List.of(tea.id(), pudding.id()), true)))
				.isInstanceOf(UnavailableDishInMenuSetException.class);

		signInAs("ROLE_CUSTOMER");
		assertThat(catalog.dishes("ITCAT ", null, null, DEFAULT_PAGE).items()).extracting(DishView::id)
				.containsExactly(tea.id());
		assertThatThrownBy(() -> catalog.dish(pudding.id())).isInstanceOf(DishNotFoundException.class);
		assertThatThrownBy(() -> catalog.menuSet(withPudding.id())).isInstanceOf(MenuSetNotFoundException.class);
	}


	@Test
	void appliesVisibilityAndSortingRulesToServices() {
		ServiceView karaoke = catalog
				.createService(new ServiceInput("ITCAT Karaoke", null, "gói", new BigDecimal("1500000"), true));
		ServiceView gate = catalog
				.createService(new ServiceInput("ITCAT Cổng hoa", null, "bộ", new BigDecimal("2000000"), false));
		flushAndClear();

		assertThat(catalog.services("ITCAT ", null, new PageQuery(0, 20, "unitPrice,desc")).items())
				.extracting(ServiceView::id).containsExactly(gate.id(), karaoke.id());
		assertThatThrownBy(() -> catalog.services(null, null, new PageQuery(0, 20, "version,asc")))
				.isInstanceOf(InvalidSortException.class);

		signInAs("ROLE_CUSTOMER");
		assertThat(catalog.services("ITCAT ", null, DEFAULT_PAGE).items()).extracting(ServiceView::id)
				.containsExactly(karaoke.id());
	}


	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}


	private static void signInAs(String authority) {
		SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", null, authority));
	}
}
