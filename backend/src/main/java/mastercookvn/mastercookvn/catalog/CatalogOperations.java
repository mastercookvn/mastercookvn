package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;

public interface CatalogOperations {
	PageResponse<CategoryView> categories(Boolean active, PageQuery page);


	CategoryView createCategory(CategoryInput request);


	CategoryView updateCategory(UUID categoryId, CategoryInput request);


	PageResponse<DishView> dishes(String q, UUID categoryId, Boolean available, PageQuery page);


	DishView dish(UUID dishId);


	DishView createDish(DishInput request);


	DishView updateDish(UUID dishId, DishInput request);


	PageResponse<MenuSetView> menuSets(String q, Boolean available, PageQuery page);


	MenuSetView menuSet(UUID menuSetId);


	MenuSetView createMenuSet(MenuSetInput request);


	MenuSetView updateMenuSet(UUID menuSetId, MenuSetInput request);


	PageResponse<IngredientView> ingredients(String q, Boolean active, PageQuery page);


	IngredientView createIngredient(IngredientInput request);


	IngredientView updateIngredient(UUID ingredientId, IngredientInput request);


	PageResponse<RecipeView> affectedDishes(UUID ingredientId, PageQuery page);


	RecipeView recipe(UUID dishId);


	RecipeView updateRecipe(UUID dishId, RecipeInput request);


	PageResponse<ServiceView> services(String q, Boolean active, PageQuery page);


	ServiceView createService(ServiceInput request);


	ServiceView updateService(UUID serviceId, ServiceInput request);
}
