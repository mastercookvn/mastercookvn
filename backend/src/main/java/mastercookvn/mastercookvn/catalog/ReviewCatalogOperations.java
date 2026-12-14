package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("api-review")
public class ReviewCatalogOperations implements CatalogOperations {
	@Override
	public PageResponse<CategoryView> categories(Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public CategoryView createCategory(CategoryInput request) {
		throw new NotImplementedException();
	}


	@Override
	public CategoryView updateCategory(UUID categoryId, CategoryInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<DishView> dishes(String q, UUID categoryId, Boolean available, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public DishView dish(UUID dishId) {
		throw new NotImplementedException();
	}


	@Override
	public DishView createDish(DishInput request) {
		throw new NotImplementedException();
	}


	@Override
	public DishView updateDish(UUID dishId, DishInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<MenuSetView> menuSets(String q, Boolean available, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public MenuSetView menuSet(UUID menuSetId) {
		throw new NotImplementedException();
	}


	@Override
	public MenuSetView createMenuSet(MenuSetInput request) {
		throw new NotImplementedException();
	}


	@Override
	public MenuSetView updateMenuSet(UUID menuSetId, MenuSetInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<IngredientView> ingredients(String q, Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public IngredientView createIngredient(IngredientInput request) {
		throw new NotImplementedException();
	}


	@Override
	public IngredientView updateIngredient(UUID ingredientId, IngredientInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<RecipeView> affectedDishes(UUID ingredientId, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public RecipeView recipe(UUID dishId) {
		throw new NotImplementedException();
	}


	@Override
	public RecipeView updateRecipe(UUID dishId, RecipeInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<ServiceView> services(String q, Boolean active, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public ServiceView createService(ServiceInput request) {
		throw new NotImplementedException();
	}


	@Override
	public ServiceView updateService(UUID serviceId, ServiceInput request) {
		throw new NotImplementedException();
	}
}
