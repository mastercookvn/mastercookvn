package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
@Profile("!api-review")
public class CatalogService implements CatalogOperations {
	private final DishCatalogService dishes;

	private final MenuCatalogService menus;

	private final RecipeCatalogService recipes;

	private final ServiceCatalogService services;

	@Lazy
	public CatalogService(DishCatalogService dishes, MenuCatalogService menus, RecipeCatalogService recipes,
			ServiceCatalogService services) {
		this.dishes = dishes;
		this.menus = menus;
		this.recipes = recipes;
		this.services = services;
	}


	@Transactional(readOnly = true)
	public PageResponse<CategoryView> categories(Boolean active, PageQuery page) {
		return dishes.categories(active, page);
	}


	@Transactional
	public CategoryView createCategory(CategoryInput request) {
		return dishes.createCategory(request);
	}


	@Transactional
	public CategoryView updateCategory(UUID categoryId, CategoryInput request) {
		return dishes.updateCategory(categoryId, request);
	}


	@Transactional(readOnly = true)
	public PageResponse<DishView> dishes(String q, UUID categoryId, Boolean available, PageQuery page) {
		return dishes.dishes(q, categoryId, available, page);
	}


	@Transactional(readOnly = true)
	public DishView dish(UUID dishId) {
		return dishes.dish(dishId);
	}


	@Transactional
	public DishView createDish(DishInput request) {
		return dishes.createDish(request);
	}


	@Transactional
	public DishView updateDish(UUID dishId, DishInput request) {
		return dishes.updateDish(dishId, request);
	}


	@Transactional(readOnly = true)
	public PageResponse<MenuSetView> menuSets(String q, Boolean available, PageQuery page) {
		return menus.menuSets(q, available, page);
	}


	@Transactional(readOnly = true)
	public MenuSetView menuSet(UUID menuSetId) {
		return menus.menuSet(menuSetId);
	}


	@Transactional
	public MenuSetView createMenuSet(MenuSetInput request) {
		return menus.createMenuSet(request);
	}


	@Transactional
	public MenuSetView updateMenuSet(UUID menuSetId, MenuSetInput request) {
		return menus.updateMenuSet(menuSetId, request);
	}


	@Transactional(readOnly = true)
	public PageResponse<IngredientView> ingredients(String q, Boolean active, PageQuery page) {
		return recipes.ingredients(q, active, page);
	}


	@Transactional
	public IngredientView createIngredient(IngredientInput request) {
		return recipes.createIngredient(request);
	}


	@Transactional
	public IngredientView updateIngredient(UUID ingredientId, IngredientInput request) {
		return recipes.updateIngredient(ingredientId, request);
	}


	@Transactional(readOnly = true)
	public PageResponse<RecipeView> affectedDishes(UUID ingredientId, PageQuery page) {
		return recipes.affectedDishes(ingredientId, page);
	}


	@Transactional(readOnly = true)
	public RecipeView recipe(UUID dishId) {
		return recipes.recipe(dishId);
	}


	@Transactional
	public RecipeView updateRecipe(UUID dishId, RecipeInput request) {
		return recipes.updateRecipe(dishId, request);
	}


	@Transactional(readOnly = true)
	public PageResponse<ServiceView> services(String q, Boolean active, PageQuery page) {
		return services.services(q, active, page);
	}


	@Transactional
	public ServiceView createService(ServiceInput request) {
		return services.createService(request);
	}


	@Transactional
	public ServiceView updateService(UUID serviceId, ServiceInput request) {
		return services.updateService(serviceId, request);
	}
}
