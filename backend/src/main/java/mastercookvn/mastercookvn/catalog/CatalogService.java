package mastercookvn.mastercookvn.catalog;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;
import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.attachments.AttachmentRepository;
import mastercookvn.mastercookvn.attachments.AttachmentUrls;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import mastercookvn.mastercookvn.security.ApiRoles;
import mastercookvn.mastercookvn.settings.PricingParameters;
import mastercookvn.mastercookvn.settings.PricingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
@Profile("!api-review")
public class CatalogService implements CatalogOperations {
	private static final Set<String> CATEGORY_SORT_FIELDS = Set.of("sortOrder", "name");

	private static final Set<String> DISH_SORT_FIELDS = Set.of("name", "standardPrice");

	private static final Set<String> MENU_SET_SORT_FIELDS = Set.of("name");

	private static final Set<String> INGREDIENT_SORT_FIELDS = Set.of("name", "currentPrice");

	private static final Set<String> SERVICE_SORT_FIELDS = Set.of("name", "unitPrice");

	private static final Map<String, String> AFFECTED_DISH_SORT_FIELDS = Map.of("dishId", "id");

	private static final Sort.Order SORT_ORDER_ASC = Sort.Order.asc("sortOrder");

	private static final Sort.Order NAME_ASC = Sort.Order.asc("name");

	private static final Sort.Order ID_ASC = Sort.Order.asc("id");

	private static final Comparator<RecipeLine> RECIPE_LINE_ORDER = Comparator
			.comparing((RecipeLine line) -> line.getIngredient().getName())
			.thenComparing(line -> line.getIngredient().getId());

	private final DishCategoryRepository dishCategoryRepository;

	private final DishRepository dishRepository;

	private final MenuSetRepository menuSetRepository;

	private final MenuSetDishRepository menuSetDishRepository;

	private final IngredientRepository ingredientRepository;

	private final RecipeLineRepository recipeLineRepository;

	private final ServiceRepository serviceRepository;

	private final AttachmentRepository attachmentRepository;

	private final AttachmentUrls attachmentUrls;

	private final PricingSettings pricingSettings;

	@Lazy
	public CatalogService(DishCategoryRepository dishCategoryRepository, DishRepository dishRepository,
			MenuSetRepository menuSetRepository, MenuSetDishRepository menuSetDishRepository,
			IngredientRepository ingredientRepository, RecipeLineRepository recipeLineRepository,
			ServiceRepository serviceRepository, AttachmentRepository attachmentRepository,
			AttachmentUrls attachmentUrls, PricingSettings pricingSettings) {
		this.dishCategoryRepository = dishCategoryRepository;
		this.dishRepository = dishRepository;
		this.menuSetRepository = menuSetRepository;
		this.menuSetDishRepository = menuSetDishRepository;
		this.ingredientRepository = ingredientRepository;
		this.recipeLineRepository = recipeLineRepository;
		this.serviceRepository = serviceRepository;
		this.attachmentRepository = attachmentRepository;
		this.attachmentUrls = attachmentUrls;
		this.pricingSettings = pricingSettings;
	}


	@Transactional(readOnly = true)
	public PageResponse<CategoryView> categories(Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, SORT_ORDER_ASC, CATEGORY_SORT_FIELDS);
		Boolean visibleActive = visibleState(active);
		Page<DishCategory> categories = visibleActive == null
				? dishCategoryRepository.findAll(pageable)
				: dishCategoryRepository.findByActive(visibleActive, pageable);
		return PageQueries.toResponse(categories, CatalogService::toCategoryView);
	}


	@Transactional
	public CategoryView createCategory(CategoryInput request) {
		DishCategory category = new DishCategory();
		applyCategory(category, request);
		return toCategoryView(dishCategoryRepository.save(category));
	}


	@Transactional
	public CategoryView updateCategory(UUID categoryId, CategoryInput request) {
		DishCategory category = dishCategoryRepository.findByIdForUpdate(categoryId)
				.orElseThrow(DishCategoryNotFoundException::new);
		applyCategory(category, request);
		DishCategory saved = dishCategoryRepository.save(category);
		if (!saved.isActive()) {
			menuSetRepository.deactivateContainingCategory(categoryId);
		}
		return toCategoryView(saved);
	}


	@Transactional(readOnly = true)
	public PageResponse<DishView> dishes(String q, UUID categoryId, Boolean available, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, NAME_ASC, DISH_SORT_FIELDS);
		Boolean visibleAvailable = visibleState(available);
		Boolean categoryActive = viewerIsManager() ? null : Boolean.TRUE;
		Page<Dish> dishes = dishRepository.search(SearchPatterns.contains(q), categoryId, visibleAvailable,
				categoryActive, pageable);
		return PageQueries.toResponse(dishes, dish -> toDishView(dish, null));
	}


	@Transactional(readOnly = true)
	public DishView dish(UUID dishId) {
		Dish dish = dishRepository.findById(dishId).filter(found -> isServing(found) || viewerIsManager())
				.orElseThrow(DishNotFoundException::new);
		return toDishView(dish, null);
	}


	@Transactional
	public DishView createDish(DishInput request) {
		DishCategory category = dishCategoryRepository.findByIdForShare(request.categoryId())
				.orElseThrow(DishCategoryNotFoundException::new);
		if (!category.isActive()) {
			throw new InactiveDishCategoryException();
		}
		Dish dish = new Dish();
		applyDish(dish, category, request);
		return toDishView(dishRepository.save(dish), null);
	}


	@Transactional
	public DishView updateDish(UUID dishId, DishInput request) {
		DishCategory category = dishCategoryRepository.findByIdForShare(request.categoryId())
				.orElseThrow(DishCategoryNotFoundException::new);
		Dish dish = dishRepository.findByIdForUpdate(dishId).orElseThrow(DishNotFoundException::new);
		if (!category.isActive() && !category.getId().equals(dish.getCategory().getId())) {
			throw new InactiveDishCategoryException();
		}
		applyDish(dish, category, request);
		Dish saved = dishRepository.save(dish);
		if (saved.isAvailable()) {
			return toDishView(saved, null);
		}
		menuSetRepository.deactivateContainingDish(dishId);
		List<MenuSetReference> affectedMenuSets = menuSetDishRepository.findWithMenuSetByDishId(dishId).stream()
				.map(MenuSetDish::getMenuSet)
				.map(menuSet -> new MenuSetReference(menuSet.getId(), menuSet.getName(), menuSet.isAvailable()))
				.toList();
		return toDishView(saved, affectedMenuSets);
	}


	@Transactional(readOnly = true)
	public PageResponse<MenuSetView> menuSets(String q, Boolean available, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, NAME_ASC, MENU_SET_SORT_FIELDS);
		Page<MenuSet> menuSets = menuSetRepository.search(SearchPatterns.contains(q), visibleState(available),
				pageable);
		Map<UUID, List<Dish>> dishesByMenuSet = dishesByMenuSet(
				menuSets.getContent().stream().map(MenuSet::getId).toList());
		return PageQueries.toResponse(menuSets,
				menuSet -> toMenuSetView(menuSet, dishesByMenuSet.getOrDefault(menuSet.getId(), List.of())));
	}


	@Transactional(readOnly = true)
	public MenuSetView menuSet(UUID menuSetId) {
		MenuSet menuSet = menuSetRepository.findById(menuSetId)
				.filter(found -> found.isAvailable() || viewerIsManager()).orElseThrow(MenuSetNotFoundException::new);
		return toMenuSetView(menuSet, dishesByMenuSet(List.of(menuSetId)).getOrDefault(menuSetId, List.of()));
	}


	@Transactional
	public MenuSetView createMenuSet(MenuSetInput request) {
		List<Dish> dishes = lockMenuSetDishes(request.dishIds());
		validateMenuSetDishes(dishes, Set.of(), request.available());
		MenuSet menuSet = new MenuSet();
		applyMenuSet(menuSet, request);
		MenuSet saved = menuSetRepository.save(menuSet);
		saveMenuSetDishes(saved, dishes);
		return toMenuSetView(saved, dishes);
	}


	@Transactional
	public MenuSetView updateMenuSet(UUID menuSetId, MenuSetInput request) {
		List<Dish> dishes = lockMenuSetDishes(request.dishIds());
		MenuSet menuSet = menuSetRepository.findByIdForUpdate(menuSetId).orElseThrow(MenuSetNotFoundException::new);
		validateMenuSetDishes(dishes, Set.copyOf(menuSetDishRepository.findDishIdsByMenuSetId(menuSetId)),
				request.available());
		applyMenuSet(menuSet, request);
		MenuSet saved = menuSetRepository.save(menuSet);
		menuSetDishRepository.deleteByMenuSetId(menuSetId);
		saveMenuSetDishes(saved, dishes);
		return toMenuSetView(saved, dishes);
	}


	@Transactional(readOnly = true)
	public PageResponse<IngredientView> ingredients(String q, Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, NAME_ASC, INGREDIENT_SORT_FIELDS);
		Page<Ingredient> ingredients = ingredientRepository.search(SearchPatterns.contains(q), active, pageable);
		return PageQueries.toResponse(ingredients, CatalogService::toIngredientView);
	}


	@Transactional
	public IngredientView createIngredient(IngredientInput request) {
		Ingredient ingredient = new Ingredient();
		applyIngredient(ingredient, request);
		return toIngredientView(ingredientRepository.save(ingredient));
	}


	@Transactional
	public IngredientView updateIngredient(UUID ingredientId, IngredientInput request) {
		Ingredient ingredient = ingredientRepository.findById(ingredientId)
				.orElseThrow(IngredientNotFoundException::new);
		if (!ingredient.getStandardUnit().equals(request.standardUnit().strip())) {
			throw new IngredientUnitChangeNotAllowedException();
		}
		applyIngredient(ingredient, request);
		return toIngredientView(ingredientRepository.save(ingredient));
	}


	@Transactional(readOnly = true)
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


	@Transactional(readOnly = true)
	public RecipeView recipe(UUID dishId) {
		Dish dish = dishRepository.findById(dishId).orElseThrow(DishNotFoundException::new);
		return toRecipeView(dish, recipeLinesByDish(List.of(dishId)).getOrDefault(dishId, List.of()),
				pricingSettings.current());
	}


	@Transactional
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


	@Transactional(readOnly = true)
	public PageResponse<ServiceView> services(String q, Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, NAME_ASC, SERVICE_SORT_FIELDS);
		Page<Service> services = serviceRepository.search(SearchPatterns.contains(q), visibleState(active), pageable);
		return PageQueries.toResponse(services, CatalogService::toServiceView);
	}


	@Transactional
	public ServiceView createService(ServiceInput request) {
		Service service = new Service();
		applyService(service, request);
		return toServiceView(serviceRepository.save(service));
	}


	@Transactional
	public ServiceView updateService(UUID serviceId, ServiceInput request) {
		Service service = serviceRepository.findById(serviceId).orElseThrow(ServiceNotFoundException::new);
		applyService(service, request);
		return toServiceView(serviceRepository.save(service));
	}


	private static Boolean visibleState(Boolean requested) {
		if (viewerIsManager()) {
			return requested;
		}
		if (Boolean.FALSE.equals(requested)) {
			throw new InactiveCatalogFilterForbiddenException();
		}
		return Boolean.TRUE;
	}


	private static boolean viewerIsManager() {
		return ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.BRANCH_MANAGER});
	}


	private void applyDish(Dish dish, DishCategory category, DishInput request) {
		String externalImageUrl = DishImages.normalizeExternalUrl(request.externalImageUrl());
		DishImages.validateSources(request.imageId(), externalImageUrl);
		dish.setCategory(category);
		dish.setName(request.name().strip());
		dish.setDescription(blankToNull(request.description()));
		dish.setImage(request.imageId() == null
				? null
				: attachmentRepository.findById(request.imageId()).orElseThrow(DishImageNotFoundException::new));
		dish.setExternalImageUrl(externalImageUrl);
		dish.setStandardPrice(request.standardPrice());
		dish.setAvailable(request.available());
	}


	private List<Dish> lockMenuSetDishes(List<UUID> dishIds) {
		if (new HashSet<>(dishIds).size() != dishIds.size()) {
			throw new DuplicateMenuSetDishException();
		}
		List<UUID> categoryIds = dishRepository.findCategoryIdsByIdIn(dishIds);
		if (!categoryIds.isEmpty()) {
			dishCategoryRepository.findForShareByIdIn(categoryIds);
		}
		Map<UUID, Dish> found = dishRepository.findWithCategoryForShareByIdIn(dishIds).stream()
				.collect(toMap(Dish::getId, Function.identity()));
		return dishIds.stream().map(dishId -> {
			Dish dish = found.get(dishId);
			if (dish == null) {
				throw new DishNotFoundException();
			}
			return dish;
		}).toList();
	}


	private static void validateMenuSetDishes(List<Dish> dishes, Set<UUID> currentDishIds, boolean available) {
		for (Dish dish : dishes) {
			if (!isServing(dish) && !currentDishIds.contains(dish.getId())) {
				throw new UnavailableDishInMenuSetException();
			}
			if (!isServing(dish) && available) {
				throw new MenuSetHasUnavailableDishException();
			}
		}
	}


	private static boolean isServing(Dish dish) {
		return dish.isAvailable() && dish.getCategory().isActive();
	}


	private void saveMenuSetDishes(MenuSet menuSet, List<Dish> dishes) {
		for (int position = 0; position < dishes.size(); position++) {
			Dish dish = dishes.get(position);
			MenuSetDish item = new MenuSetDish();
			item.setId(new MenuSetDish.Key(menuSet.getId(), dish.getId()));
			item.setMenuSet(menuSet);
			item.setDish(dish);
			item.setSortOrder(position);
			menuSetDishRepository.save(item);
		}
	}


	private Map<UUID, List<Dish>> dishesByMenuSet(Collection<UUID> menuSetIds) {
		if (menuSetIds.isEmpty()) {
			return Map.of();
		}
		return menuSetDishRepository.findWithDishByMenuSetIdIn(menuSetIds).stream().collect(groupingBy(
				item -> item.getId().menuSetId(), LinkedHashMap::new, mapping(MenuSetDish::getDish, toList())));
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


	private static void applyCategory(DishCategory category, CategoryInput request) {
		category.setName(request.name().strip());
		category.setSortOrder(request.sortOrder());
		category.setActive(request.active());
	}


	private static void applyMenuSet(MenuSet menuSet, MenuSetInput request) {
		menuSet.setName(request.name().strip());
		menuSet.setDescription(blankToNull(request.description()));
		menuSet.setAvailable(request.available());
	}


	private static void applyIngredient(Ingredient ingredient, IngredientInput request) {
		ingredient.setName(request.name().strip());
		ingredient.setStandardUnit(request.standardUnit().strip());
		ingredient.setCurrentPrice(request.currentPrice());
		ingredient.setActive(request.active());
	}


	private static void applyService(Service service, ServiceInput request) {
		service.setName(request.name().strip());
		service.setDescription(blankToNull(request.description()));
		service.setUnit(request.unit().strip());
		service.setUnitPrice(request.unitPrice());
		service.setActive(request.active());
	}


	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}


	private static CategoryView toCategoryView(DishCategory category) {
		return new CategoryView(category.getId(), category.getName(), category.getSortOrder(), category.isActive());
	}


	private DishView toDishView(Dish dish, List<MenuSetReference> affectedMenuSets) {
		UUID imageId = dish.getImage() == null ? null : dish.getImage().getId();
		String imageUrl = dish.getExternalImageUrl() != null
				? dish.getExternalImageUrl()
				: attachmentUrls.urlFor(dish.getImage());
		return DishView.builder().id(dish.getId()).categoryId(dish.getCategory().getId()).name(dish.getName())
				.description(dish.getDescription()).imageId(imageId).imageUrl(imageUrl)
				.externalImageUrl(dish.getExternalImageUrl()).standardPrice(dish.getStandardPrice())
				.available(dish.isAvailable()).affectedMenuSets(affectedMenuSets).build();
	}


	private MenuSetView toMenuSetView(MenuSet menuSet, List<Dish> dishes) {
		BigDecimal price = dishes.stream().map(Dish::getStandardPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
		return new MenuSetView(menuSet.getId(), menuSet.getName(), menuSet.getDescription(), menuSet.isAvailable(),
				dishes.stream().map(dish -> toDishView(dish, null)).toList(), price);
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


	private static ServiceView toServiceView(Service service) {
		return new ServiceView(service.getId(), service.getName(), service.getDescription(), service.getUnit(),
				service.getUnitPrice(), service.isActive());
	}
}
