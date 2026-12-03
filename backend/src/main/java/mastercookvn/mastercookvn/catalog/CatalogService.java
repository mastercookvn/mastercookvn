package mastercookvn.mastercookvn.catalog;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

@Service
public class CatalogService {
	public PageResponse<CategoryView> categories(Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	public CategoryView createCategory(CategoryInput request) {
		throw new NotImplementedException();
	}


	public CategoryView updateCategory(UUID categoryId, CategoryInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<DishView> dishes(String q, UUID categoryId, Boolean available, PageQuery page) {
		throw new NotImplementedException();
	}


	public DishView dish(UUID dishId) {
		throw new NotImplementedException();
	}


	public DishView createDish(DishInput request) {
		throw new NotImplementedException();
	}


	public DishView updateDish(UUID dishId, DishInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<MenuSetView> menuSets(String q, Boolean available, PageQuery page) {
		throw new NotImplementedException();
	}


	public MenuSetView menuSet(UUID menuSetId) {
		throw new NotImplementedException();
	}


	public MenuSetView createMenuSet(MenuSetInput request) {
		throw new NotImplementedException();
	}


	public MenuSetView updateMenuSet(UUID menuSetId, MenuSetInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<IngredientView> ingredients(String q, Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	public IngredientView createIngredient(IngredientInput request) {
		throw new NotImplementedException();
	}


	public IngredientView updateIngredient(UUID ingredientId, IngredientInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<RecipeView> affectedDishes(UUID ingredientId, PageQuery page) {
		throw new NotImplementedException();
	}


	public RecipeView recipe(UUID dishId) {
		throw new NotImplementedException();
	}


	public RecipeView updateRecipe(UUID dishId, RecipeInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<ServiceView> services(String q, Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	public ServiceView createService(ServiceInput request) {
		throw new NotImplementedException();
	}


	public ServiceView updateService(UUID serviceId, ServiceInput request) {
		throw new NotImplementedException();
	}
}
