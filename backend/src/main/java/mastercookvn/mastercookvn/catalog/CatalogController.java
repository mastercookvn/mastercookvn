package mastercookvn.mastercookvn.catalog;

import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "02. Catalog")
public class CatalogController {
	private final CatalogOperations service;

	public CatalogController(CatalogOperations service) {
		this.service = service;
	}


	@GetMapping("/dish-categories")
	@Operation(summary = "List dish categories", description = "Sort fields: sortOrder (default: ascending), name. Public requests only see active categories; only managers may filter for inactive ones.")
	@ApiAccess(rules = "UC-DM-01; UC-DT-01; BR04")
	public PageResponse<CategoryView> categories(@RequestParam(required = false) Boolean active,
			@Valid @ParameterObject PageQuery page) {
		return service.categories(active, page);
	}


	@PostMapping("/dish-categories")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a dish category")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-01; BR04")
	public CategoryView createCategory(@Valid @RequestBody CategoryInput request) {
		return service.createCategory(request);
	}


	@PutMapping("/dish-categories/{categoryId}")
	@Operation(summary = "Update or deactivate a dish category")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-01; BR04")
	public CategoryView updateCategory(@PathVariable UUID categoryId, @Valid @RequestBody CategoryInput request) {
		return service.updateCategory(categoryId, request);
	}


	@GetMapping("/dishes")
	@Operation(summary = "Search dishes", description = "Sort fields: name (default: ascending), standardPrice. Public requests only see available dishes; only managers may filter for unavailable ones.")
	@ApiAccess(rules = "UC-DM-01; UC-DT-01; BR04")
	public PageResponse<DishView> dishes(@RequestParam(required = false) String q,
			@RequestParam(required = false) UUID categoryId, @RequestParam(required = false) Boolean available,
			@Valid @ParameterObject PageQuery page) {
		return service.dishes(q, categoryId, available, page);
	}


	@GetMapping("/dishes/{dishId}")
	@Operation(summary = "Get a dish", description = "Only managers can retrieve unavailable dishes through the catalog. Historical records use separate snapshots.")
	@ApiAccess(rules = "UC-DM-01; UC-DT-01; BR04")
	public DishView dish(@PathVariable UUID dishId) {
		return service.dish(dishId);
	}


	@PostMapping("/dishes")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a dish")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-01; BR04")
	public DishView createDish(@Valid @RequestBody DishInput request) {
		return service.createDish(request);
	}


	@PutMapping("/dishes/{dishId}")
	@Operation(summary = "Update or deactivate a dish", description = "Does not change existing contracts. Menu sets containing an unavailable dish must be updated separately.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-01; BR04")
	public DishView updateDish(@PathVariable UUID dishId, @Valid @RequestBody DishInput request) {
		return service.updateDish(dishId, request);
	}


	@GetMapping("/menu-sets")
	@Operation(summary = "List menu sets", description = "Default sort: name,asc. The price is the sum of dish prices. Public requests only see available menu sets.")
	@ApiAccess(rules = "UC-DM-02; UC-DT-01; BR04")
	public PageResponse<MenuSetView> menuSets(@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean available, @Valid @ParameterObject PageQuery page) {
		return service.menuSets(q, available, page);
	}


	@GetMapping("/menu-sets/{menuSetId}")
	@Operation(summary = "Get a menu set", description = "Only managers can retrieve unavailable menu sets.")
	@ApiAccess(rules = "UC-DM-02; UC-DT-01; BR04")
	public MenuSetView menuSet(@PathVariable UUID menuSetId) {
		return service.menuSet(menuSetId);
	}


	@PostMapping("/menu-sets")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a menu set", description = "dishIds are ordered and must be unique. The client cannot set the menu set price.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-02; BR04")
	public MenuSetView createMenuSet(@Valid @RequestBody MenuSetInput request) {
		return service.createMenuSet(request);
	}


	@PutMapping("/menu-sets/{menuSetId}")
	@Operation(summary = "Update or deactivate a menu set")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-02; BR04")
	public MenuSetView updateMenuSet(@PathVariable UUID menuSetId, @Valid @RequestBody MenuSetInput request) {
		return service.updateMenuSet(menuSetId, request);
	}


	@GetMapping("/ingredients")
	@Operation(summary = "List ingredients", description = "Sort fields: name (default: ascending), currentPrice.")
	@ApiAccess(value = {BRANCH_MANAGER, STOREKEEPER, ACCOUNTANT}, rules = "UC-DM-03; UC-KHO-01; BR05; BR06")
	public PageResponse<IngredientView> ingredients(@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean active, @Valid @ParameterObject PageQuery page) {
		return service.ingredients(q, active, page);
	}


	@PostMapping("/ingredients")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create an ingredient")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-03; BR04")
	public IngredientView createIngredient(@Valid @RequestBody IngredientInput request) {
		return service.createIngredient(request);
	}


	@PutMapping("/ingredients/{ingredientId}")
	@Operation(summary = "Update or deactivate an ingredient", description = "Use GET /ingredients/{ingredientId}/affected-dishes to review affected dishes. Changing ingredient prices does not automatically change selling prices.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-03; BR04; BR05")
	public IngredientView updateIngredient(@PathVariable UUID ingredientId,
			@Valid @RequestBody IngredientInput request) {
		return service.updateIngredient(ingredientId, request);
	}


	@GetMapping("/ingredients/{ingredientId}/affected-dishes")
	@Operation(summary = "List affected dishes and suggested prices", description = "Default sort: dishId,asc.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-03; UC-KHO-04; BR04; BR05")
	public PageResponse<RecipeView> affectedDishes(@PathVariable UUID ingredientId,
			@Valid @ParameterObject PageQuery page) {
		return service.affectedDishes(ingredientId, page);
	}


	@GetMapping("/dishes/{dishId}/recipe")
	@Operation(summary = "Get a recipe and its suggested price", description = "When no recipe exists, lines is empty and the suggested price is null.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-03; BR03; BR04")
	public RecipeView recipe(@PathVariable UUID dishId) {
		return service.recipe(dishId);
	}


	@PutMapping("/dishes/{dishId}/recipe")
	@Operation(summary = "Replace a recipe", description = "Each ingredient appears once. Quantities are for one standard table of 10 servings.")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-03; BR03; BR04")
	public RecipeView updateRecipe(@PathVariable UUID dishId, @Valid @RequestBody RecipeInput request) {
		return service.updateRecipe(dishId, request);
	}


	@GetMapping("/services")
	@Operation(summary = "List services", description = "Sort fields: name (default: ascending), unitPrice. Public requests only see active services; only managers may filter for inactive ones.")
	@ApiAccess(rules = "UC-DM-04; UC-DT-01; BR04")
	public PageResponse<ServiceView> services(@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean active, @Valid @ParameterObject PageQuery page) {
		return service.services(q, active, page);
	}


	@PostMapping("/services")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a service")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-04; BR04")
	public ServiceView createService(@Valid @RequestBody ServiceInput request) {
		return service.createService(request);
	}


	@PutMapping("/services/{serviceId}")
	@Operation(summary = "Update or deactivate a service")
	@ApiAccess(value = BRANCH_MANAGER, rules = "UC-DM-04; BR04")
	public ServiceView updateService(@PathVariable UUID serviceId, @Valid @RequestBody ServiceInput request) {
		return service.updateService(serviceId, request);
	}
}
