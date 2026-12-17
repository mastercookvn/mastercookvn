package mastercookvn.mastercookvn.catalog;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;
import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import mastercookvn.mastercookvn.settings.PricingParameters;
import mastercookvn.mastercookvn.settings.PricingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@org.springframework.stereotype.Service
@Lazy
@Profile("!api-review")
public class RecipeCatalogService {
	private static final Set<String> INGREDIENT_SORT_FIELDS = Set.of("name", "currentPrice");

	private static final Map<String, String> AFFECTED_DISH_SORT_FIELDS = Map.of("dishId", "id");

	private static final Sort.Order NAME_ASC = Sort.Order.asc("name");

	private static final Sort.Order ID_ASC = Sort.Order.asc("id");

	private static final Comparator<RecipeLine> RECIPE_LINE_ORDER = Comparator
			.comparing((RecipeLine line) -> line.getIngredient().getName())
			.thenComparing(line -> line.getIngredient().getId());

	private final DishRepository dishRepository;

	private final IngredientRepository ingredientRepository;

	private final RecipeLineRepository recipeLineRepository;

	private final PricingSettings pricingSettings;

	public RecipeCatalogService(DishRepository dishRepository, IngredientRepository ingredientRepository,
			RecipeLineRepository recipeLineRepository, PricingSettings pricingSettings) {
		this.dishRepository = dishRepository;
		this.ingredientRepository = ingredientRepository;
		this.recipeLineRepository = recipeLineRepository;
		this.pricingSettings = pricingSettings;
	}


	public PageResponse<IngredientView> ingredients(String q, Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, NAME_ASC, INGREDIENT_SORT_FIELDS);
		Page<Ingredient> ingredients = ingredientRepository.search(SearchPatterns.contains(q), active, pageable);
		return PageQueries.toResponse(ingredients, RecipeCatalogService::toIngredientView);
	}


	public IngredientView createIngredient(IngredientInput request) {
		Ingredient ingredient = new Ingredient();
		applyIngredient(ingredient, request);
		return toIngredientView(ingredientRepository.save(ingredient));
	}


	public IngredientView updateIngredient(UUID ingredientId, IngredientInput request) {
		Ingredient ingredient = ingredientRepository.findById(ingredientId)
				.orElseThrow(IngredientNotFoundException::new);
		if (!ingredient.getStandardUnit().equals(request.standardUnit().strip())) {
			throw new IngredientUnitChangeNotAllowedException();
		}
		applyIngredient(ingredient, request);
		return toIngredientView(ingredientRepository.save(ingredient));
	}


	public PageResponse<RecipeView> affectedDishes(UUID ingredientId, PageQuery page) {
		if (ingredientRepository.findById(ingredientId).isEmpty()) {
			throw new IngredientNotFoundException();
		}
		Pageable pageable = PageQueries.toPageable(page, ID_ASC, AFFECTED_DISH_SORT_FIELDS);
		Page<Dish> dishes = dishRepository.findUsingIngredient(ingredientId, pageable);
		Map<UUID, List<RecipeLine>> linesByDish = recipeLinesByDish(
				dishes.getContent().stream().map(Dish::getId).toList());
		PricingParameters parameters = pricingSettings.current();
		return PageQueries.toResponse(dishes,
				dish -> toRecipeView(dish, linesByDish.getOrDefault(dish.getId(), List.of()), parameters));
	}


	public RecipeView recipe(UUID dishId) {
		Dish dish = dishRepository.findById(dishId).orElseThrow(DishNotFoundException::new);
		return toRecipeView(dish, recipeLinesByDish(List.of(dishId)).getOrDefault(dishId, List.of()),
				pricingSettings.current());
	}


	public RecipeView updateRecipe(UUID dishId, RecipeInput request) {
		Dish dish = dishRepository.findByIdForUpdate(dishId).orElseThrow(DishNotFoundException::new);
		Map<UUID, Ingredient> ingredients = recipeIngredients(request,
				Set.copyOf(recipeLineRepository.findIngredientIdsByDishId(dishId)));
		recipeLineRepository.deleteByDishId(dishId);
		List<RecipeLine> lines = request.lines().stream().map(input -> {
			RecipeLine line = new RecipeLine();
			line.setId(new RecipeLine.Key(dishId, input.ingredientId()));
			line.setDish(dish);
			line.setIngredient(ingredients.get(input.ingredientId()));
			line.setStandardQuantity(input.standardQuantity());
			return recipeLineRepository.save(line);
		}).sorted(RECIPE_LINE_ORDER).toList();
		return toRecipeView(dish, lines, pricingSettings.current());
	}


	private Map<UUID, Ingredient> recipeIngredients(RecipeInput request, Set<UUID> currentIngredientIds) {
		List<UUID> ingredientIds = request.lines().stream().map(RecipeLineInput::ingredientId).toList();
		if (new HashSet<>(ingredientIds).size() != ingredientIds.size()) {
			throw new DuplicateRecipeIngredientException();
		}
		Map<UUID, Ingredient> ingredients = ingredientRepository.findByIdIn(ingredientIds).stream()
				.collect(toMap(Ingredient::getId, Function.identity()));
		if (ingredients.size() != ingredientIds.size()) {
			throw new IngredientNotFoundException();
		}
		for (Ingredient ingredient : ingredients.values()) {
			if (!ingredient.isActive() && !currentIngredientIds.contains(ingredient.getId())) {
				throw new InactiveIngredientInRecipeException();
			}
		}
		return ingredients;
	}


	private Map<UUID, List<RecipeLine>> recipeLinesByDish(Collection<UUID> dishIds) {
		if (dishIds.isEmpty()) {
			return Map.of();
		}
		return recipeLineRepository.findWithIngredientByDishIdIn(dishIds).stream()
				.collect(groupingBy(line -> line.getId().dishId()));
	}


	private static void applyIngredient(Ingredient ingredient, IngredientInput request) {
		ingredient.setName(request.name().strip());
		ingredient.setStandardUnit(request.standardUnit().strip());
		ingredient.setCurrentPrice(request.currentPrice());
		ingredient.setActive(request.active());
	}


	private static IngredientView toIngredientView(Ingredient ingredient) {
		return new IngredientView(ingredient.getId(), ingredient.getName(), ingredient.getStandardUnit(),
				ingredient.getCurrentPrice(), ingredient.isActive());
	}


	private static RecipeView toRecipeView(Dish dish, List<RecipeLine> lines, PricingParameters parameters) {
		List<BigDecimal> lineCosts = lines.stream()
				.map(line -> line.getStandardQuantity().multiply(line.getIngredient().getCurrentPrice())).toList();
		List<RecipeLineView> lineViews = new ArrayList<>();
		for (int index = 0; index < lines.size(); index++) {
			RecipeLine line = lines.get(index);
			Ingredient ingredient = line.getIngredient();
			lineViews.add(new RecipeLineView(ingredient.getId(), ingredient.getName(), ingredient.getStandardUnit(),
					line.getStandardQuantity(), ingredient.getCurrentPrice(),
					RecipePricing.toWholeDong(lineCosts.get(index))));
		}
		BigDecimal estimatedCost = RecipePricing.estimatedCost(lineCosts);
		return new RecipeView(dish.getId(), lineViews, RecipePricing.toWholeDong(estimatedCost),
				parameters.targetFoodCost(), RecipePricing.suggestedPrice(estimatedCost, parameters),
				dish.getStandardPrice());
	}


}
