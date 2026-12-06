package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.attachments.AttachmentRepository;
import mastercookvn.mastercookvn.settings.BusinessDefaults;
import mastercookvn.mastercookvn.settings.PricingSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class CatalogServiceTest {
	private static final PageQuery DEFAULT_PAGE = new PageQuery(null, null, null);

	private final DishCategoryRepository categories = mock(DishCategoryRepository.class);

	private final DishRepository dishes = mock(DishRepository.class);

	private final MenuSetRepository menuSets = mock(MenuSetRepository.class);

	private final MenuSetDishRepository menuSetDishes = mock(MenuSetDishRepository.class);

	private final IngredientRepository ingredients = mock(IngredientRepository.class);

	private final RecipeLineRepository recipeLines = mock(RecipeLineRepository.class);

	private final ServiceRepository services = mock(ServiceRepository.class);

	private final AttachmentRepository attachments = mock(AttachmentRepository.class);

	private final CatalogService catalog = new CatalogService(categories, dishes, menuSets, menuSetDishes,
			ingredients, recipeLines, services, attachments,
			new PricingSettings(new BusinessDefaults(new BigDecimal("0.35"), new BigDecimal("500"))));

	private final DishCategory mainCourse = category("Món chính");

	@BeforeEach
	void setUp() {
		when(categories.save(any(DishCategory.class))).thenAnswer(returnsFirstArg());
		when(dishes.save(any(Dish.class))).thenAnswer(returnsFirstArg());
		when(menuSets.save(any(MenuSet.class))).thenAnswer(returnsFirstArg());
		when(menuSetDishes.save(any(MenuSetDish.class))).thenAnswer(returnsFirstArg());
		when(ingredients.save(any(Ingredient.class))).thenAnswer(returnsFirstArg());
		when(recipeLines.save(any(RecipeLine.class))).thenAnswer(returnsFirstArg());
		when(services.save(any(Service.class))).thenAnswer(returnsFirstArg());
		when(categories.findByActive(anyBoolean(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
		when(categories.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
		when(dishes.search(any(), any(), any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
		when(categories.findById(mainCourse.getId())).thenReturn(Optional.of(mainCourse));
	}


	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void anonymousViewerOnlySeesActiveCategories() {
		catalog.categories(null, DEFAULT_PAGE);

		verify(categories).findByActive(eq(true), any(Pageable.class));
		verify(categories, never()).findAll(any(Pageable.class));
	}


	@Test
	void managerWithoutFilterSeesActiveAndInactiveCategories() {
		signInAs("ROLE_BRANCH_MANAGER");

		catalog.categories(null, DEFAULT_PAGE);

		verify(categories).findAll(any(Pageable.class));
	}


	@Test
	void customerCannotFilterForInactiveRecords() {
		signInAs("ROLE_CUSTOMER");

		assertThatThrownBy(() -> catalog.services(null, false, DEFAULT_PAGE))
				.isInstanceOfSatisfying(InactiveCatalogFilterForbiddenException.class,
						failure -> assertThat(failure.kind()).isEqualTo(Kind.FORBIDDEN));
	}


	@Test
	void publicDishSearchOnlyReturnsAvailableDishesAndEscapesWildcards() {
		catalog.dishes("50%", null, null, DEFAULT_PAGE);

		verify(dishes).search(eq("%50\\%%"), isNull(), eq(true), any(Pageable.class));
	}


	@Test
	void publicViewerCannotOpenUnavailableDish() {
		Dish dish = dish("Gà hấp", "450000", false);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));

		assertThatThrownBy(() -> catalog.dish(dish.getId())).isInstanceOf(DishNotFoundException.class);
	}


	@Test
	void createsCategoryWithTrimmedName() {
		CategoryView created = catalog.createCategory(new CategoryInput("  Khai vị  ", 0, true));

		assertThat(created.name()).isEqualTo("Khai vị");
		assertThat(created.active()).isTrue();
	}


	@Test
	void rejectsDishInMissingCategory() {
		assertThatThrownBy(() -> catalog.createDish(
				new DishInput(UUID.randomUUID(), "Gà hấp", null, null, new BigDecimal("450000"), true)))
				.isInstanceOf(DishCategoryNotFoundException.class);
	}


	@Test
	void createsDishWithoutImageUrlOrMenuSetList() {
		DishView created = catalog.createDish(
				new DishInput(mainCourse.getId(), " Gà hấp ", "  ", null, new BigDecimal("450000"), true));

		assertThat(created.name()).isEqualTo("Gà hấp");
		assertThat(created.description()).isNull();
		assertThat(created.imageUrl()).isNull();
		assertThat(created.affectedMenuSets()).isNull();
	}


	@Test
	void listsMenuSetsContainingDishWhenItIsDeactivated() {
		Dish dish = dish("Gà hấp", "450000", true);
		MenuSet weddingSet = menuSet("Tiệc cưới A", true);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));
		when(menuSetDishes.findWithMenuSetByDishId(dish.getId())).thenReturn(List.of(item(weddingSet, dish, 0)));

		DishView updated = catalog.updateDish(dish.getId(),
				new DishInput(mainCourse.getId(), "Gà hấp", null, null, new BigDecimal("450000"), false));

		assertThat(updated.affectedMenuSets())
				.containsExactly(new MenuSetReference(weddingSet.getId(), "Tiệc cưới A", true));
	}


	@Test
	void hidesMenuSetListWhileDishStaysAvailable() {
		Dish dish = dish("Gà hấp", "450000", true);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));

		DishView updated = catalog.updateDish(dish.getId(),
				new DishInput(mainCourse.getId(), "Gà hấp", null, null, new BigDecimal("480000"), true));

		assertThat(updated.affectedMenuSets()).isNull();
		verify(menuSetDishes, never()).findWithMenuSetByDishId(any());
	}


	@Test
	void calculatesMenuSetPriceFromDishesInChosenOrder() {
		Dish salad = dish("Gỏi ngó sen", "300000", true);
		Dish chicken = dish("Gà hấp", "450000", true);
		when(dishes.findByIdIn(anyCollection())).thenReturn(List.of(chicken, salad));

		MenuSetView created = catalog
				.createMenuSet(new MenuSetInput("Tiệc cưới A", null, List.of(salad.getId(), chicken.getId()), true));

		assertThat(created.standardPrice()).isEqualByComparingTo("750000");
		assertThat(created.dishes()).extracting(DishView::id).containsExactly(salad.getId(), chicken.getId());
		verify(menuSetDishes, times(2)).save(any(MenuSetDish.class));
	}


	@Test
	void rejectsDuplicateDishesInMenuSet() {
		UUID dishId = UUID.randomUUID();

		assertThatThrownBy(() -> catalog.createMenuSet(new MenuSetInput("Set", null, List.of(dishId, dishId), true)))
				.isInstanceOf(DuplicateMenuSetDishException.class);
	}


	@Test
	void rejectsAddingUnavailableDishToMenuSet() {
		Dish stopped = dish("Gà hấp", "450000", false);
		when(dishes.findByIdIn(anyCollection())).thenReturn(List.of(stopped));

		assertThatThrownBy(
				() -> catalog.createMenuSet(new MenuSetInput("Set", null, List.of(stopped.getId()), false)))
				.isInstanceOf(UnavailableDishInMenuSetException.class);
	}


	@Test
	void refusesToTurnOnMenuSetThatStillHasUnavailableDish() {
		MenuSet weddingSet = menuSet("Tiệc cưới A", false);
		Dish stopped = dish("Gà hấp", "450000", false);
		when(menuSets.findById(weddingSet.getId())).thenReturn(Optional.of(weddingSet));
		when(menuSetDishes.findDishIdsByMenuSetId(weddingSet.getId())).thenReturn(List.of(stopped.getId()));
		when(dishes.findByIdIn(anyCollection())).thenReturn(List.of(stopped));

		assertThatThrownBy(() -> catalog.updateMenuSet(weddingSet.getId(),
				new MenuSetInput("Tiệc cưới A", null, List.of(stopped.getId()), true)))
				.isInstanceOf(MenuSetHasUnavailableDishException.class);
		verify(menuSetDishes, never()).deleteByMenuSetId(any());
	}


	@Test
	void keepsExistingUnavailableDishWhileMenuSetIsOff() {
		MenuSet weddingSet = menuSet("Tiệc cưới A", true);
		Dish stopped = dish("Gà hấp", "450000", false);
		when(menuSets.findById(weddingSet.getId())).thenReturn(Optional.of(weddingSet));
		when(menuSetDishes.findDishIdsByMenuSetId(weddingSet.getId())).thenReturn(List.of(stopped.getId()));
		when(dishes.findByIdIn(anyCollection())).thenReturn(List.of(stopped));

		MenuSetView updated = catalog.updateMenuSet(weddingSet.getId(),
				new MenuSetInput("Tiệc cưới A", null, List.of(stopped.getId()), false));

		assertThat(updated.available()).isFalse();
		verify(menuSetDishes).deleteByMenuSetId(weddingSet.getId());
	}


	@Test
	void recipeWithoutLinesHasNoCostOrSuggestedPrice() {
		Dish dish = dish("Gà hấp", "450000", true);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));

		RecipeView recipe = catalog.recipe(dish.getId());

		assertThat(recipe.lines()).isEmpty();
		assertThat(recipe.estimatedCost()).isNull();
		assertThat(recipe.suggestedPrice()).isNull();
		assertThat(recipe.targetFoodCost()).isEqualByComparingTo("0.35");
		assertThat(recipe.currentSellingPrice()).isEqualByComparingTo("450000");
	}


	@Test
	void replacesRecipeAndSuggestsRoundedPrice() {
		Dish dish = dish("Gà hấp", "450000", true);
		Ingredient chicken = ingredient("Gà", "35000", true);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));
		when(ingredients.findByIdIn(anyCollection())).thenReturn(List.of(chicken));

		RecipeView recipe = catalog.updateRecipe(dish.getId(),
				new RecipeInput(List.of(new RecipeLineInput(chicken.getId(), new BigDecimal("2")))));

		assertThat(recipe.estimatedCost()).isEqualByComparingTo("70000");
		assertThat(recipe.suggestedPrice()).isEqualByComparingTo("200000");
		verify(recipeLines).deleteByDishId(dish.getId());
	}


	@Test
	void rejectsDuplicateRecipeIngredient() {
		Dish dish = dish("Gà hấp", "450000", true);
		UUID ingredientId = UUID.randomUUID();
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));

		assertThatThrownBy(() -> catalog.updateRecipe(dish.getId(),
				new RecipeInput(List.of(new RecipeLineInput(ingredientId, BigDecimal.ONE),
						new RecipeLineInput(ingredientId, BigDecimal.TEN)))))
				.isInstanceOf(DuplicateRecipeIngredientException.class);
	}


	@Test
	void rejectsInactiveIngredientForNewRecipeLine() {
		Dish dish = dish("Gà hấp", "450000", true);
		Ingredient stopped = ingredient("Muối hột", "3000", false);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));
		when(ingredients.findByIdIn(anyCollection())).thenReturn(List.of(stopped));

		assertThatThrownBy(() -> catalog.updateRecipe(dish.getId(),
				new RecipeInput(List.of(new RecipeLineInput(stopped.getId(), BigDecimal.ONE)))))
				.isInstanceOf(InactiveIngredientInRecipeException.class);
		verify(recipeLines, never()).deleteByDishId(any());
	}


	@Test
	void keepsInactiveIngredientAlreadyInRecipe() {
		Dish dish = dish("Gà hấp", "450000", true);
		Ingredient stopped = ingredient("Muối hột", "3000", false);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));
		when(ingredients.findByIdIn(anyCollection())).thenReturn(List.of(stopped));
		when(recipeLines.findIngredientIdsByDishId(dish.getId())).thenReturn(List.of(stopped.getId()));

		RecipeView recipe = catalog.updateRecipe(dish.getId(),
				new RecipeInput(List.of(new RecipeLineInput(stopped.getId(), new BigDecimal("0.5")))));

		assertThat(recipe.lines()).hasSize(1);
	}


	@Test
	void affectedDishesRequireExistingIngredient() {
		UUID ingredientId = UUID.randomUUID();
		when(ingredients.findById(ingredientId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> catalog.affectedDishes(ingredientId, DEFAULT_PAGE))
				.isInstanceOf(IngredientNotFoundException.class);
	}


	@Test
	void rejectsUpdateOfMissingService() {
		UUID serviceId = UUID.randomUUID();
		when(services.findById(serviceId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> catalog.updateService(serviceId,
				new ServiceInput("Karaoke", null, "gói", new BigDecimal("1500000"), true)))
				.isInstanceOf(ServiceNotFoundException.class);
	}


	private static void signInAs(String authority) {
		SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", null, authority));
	}


	private static DishCategory category(String name) {
		DishCategory category = withId(new DishCategory());
		category.setName(name);
		category.setActive(true);
		return category;
	}


	private Dish dish(String name, String price, boolean available) {
		Dish dish = withId(new Dish());
		dish.setCategory(mainCourse);
		dish.setName(name);
		dish.setStandardPrice(new BigDecimal(price));
		dish.setAvailable(available);
		return dish;
	}


	private static MenuSet menuSet(String name, boolean available) {
		MenuSet menuSet = withId(new MenuSet());
		menuSet.setName(name);
		menuSet.setAvailable(available);
		return menuSet;
	}


	private static MenuSetDish item(MenuSet menuSet, Dish dish, int sortOrder) {
		MenuSetDish item = new MenuSetDish();
		item.setId(new MenuSetDish.Key(menuSet.getId(), dish.getId()));
		item.setMenuSet(menuSet);
		item.setDish(dish);
		item.setSortOrder(sortOrder);
		return item;
	}


	private static Ingredient ingredient(String name, String price, boolean active) {
		Ingredient ingredient = withId(new Ingredient());
		ingredient.setName(name);
		ingredient.setStandardUnit("kg");
		ingredient.setCurrentPrice(new BigDecimal(price));
		ingredient.setActive(active);
		return ingredient;
	}


	private static <T> T withId(T entity) {
		ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
		return entity;
	}
}
