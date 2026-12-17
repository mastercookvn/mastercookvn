package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;
import static mastercookvn.mastercookvn.catalog.CatalogVisibility.*;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Lazy
@org.springframework.stereotype.Service
@Profile("!api-review")
public class DishCatalogService {
	private static final Set<String> CATEGORY_SORT_FIELDS = Set.of("sortOrder", "name");

	private static final Set<String> DISH_SORT_FIELDS = Set.of("name", "standardPrice");

	private final DishCategoryRepository categories;

	private final DishRepository dishes;

	private final MenuCatalogService menus;

	private final DishDetails details;

	public DishCatalogService(DishCategoryRepository categories, DishRepository dishes, MenuCatalogService menus,
			DishDetails details) {
		this.categories = categories;
		this.dishes = dishes;
		this.menus = menus;
		this.details = details;
	}


	public PageResponse<CategoryView> categories(Boolean active, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("sortOrder"), CATEGORY_SORT_FIELDS);
		Boolean visibleActive = visibleState(active);
		Page<DishCategory> found = visibleActive == null
				? categories.findAll(pageable)
				: categories.findByActive(visibleActive, pageable);
		return PageQueries.toResponse(found, DishCatalogService::categoryView);
	}


	public CategoryView createCategory(CategoryInput request) {
		DishCategory category = new DishCategory();
		applyCategory(category, request);
		return categoryView(categories.save(category));
	}


	public CategoryView updateCategory(UUID categoryId, CategoryInput request) {
		DishCategory category = categories.findByIdForUpdate(categoryId)
				.orElseThrow(DishCategoryNotFoundException::new);
		applyCategory(category, request);
		DishCategory saved = categories.save(category);
		if (!saved.isActive()) {
			menus.deactivateForCategory(categoryId);
		}
		return categoryView(saved);
	}


	public PageResponse<DishView> dishes(String q, UUID categoryId, Boolean available, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), DISH_SORT_FIELDS);
		Boolean visibleAvailable = visibleState(available);
		Boolean categoryActive = viewerIsManager() ? null : Boolean.TRUE;
		Page<Dish> found = dishes.search(
				new DishRepository.DishSearch(SearchPatterns.contains(q), categoryId, visibleAvailable, categoryActive),
				pageable);
		return PageQueries.toResponse(found, dish -> details.view(dish, null));
	}


	public DishView dish(UUID dishId) {
		Dish dish = dishes.findById(dishId).filter(found -> isServing(found) || viewerIsManager())
				.orElseThrow(DishNotFoundException::new);
		return details.view(dish, null);
	}


	public DishView createDish(DishInput request) {
		DishCategory category = categories.findByIdForShare(request.categoryId())
				.orElseThrow(DishCategoryNotFoundException::new);
		if (!category.isActive()) {
			throw new InactiveDishCategoryException();
		}
		Dish dish = new Dish();
		details.apply(dish, category, request);
		return details.view(dishes.save(dish), null);
	}


	public DishView updateDish(UUID dishId, DishInput request) {
		DishCategory category = categories.findByIdForShare(request.categoryId())
				.orElseThrow(DishCategoryNotFoundException::new);
		Dish dish = dishes.findByIdForUpdate(dishId).orElseThrow(DishNotFoundException::new);
		if (!category.isActive() && !category.getId().equals(dish.getCategory().getId())) {
			throw new InactiveDishCategoryException();
		}
		details.apply(dish, category, request);
		Dish saved = dishes.save(dish);
		if (saved.isAvailable()) {
			return details.view(saved, null);
		}
		return details.view(saved, menus.deactivateForDish(dishId));
	}


	private static void applyCategory(DishCategory category, CategoryInput request) {
		category.setName(request.name().strip());
		category.setSortOrder(request.sortOrder());
		category.setActive(request.active());
	}


	private static CategoryView categoryView(DishCategory category) {
		return new CategoryView(category.getId(), category.getName(), category.getSortOrder(), category.isActive());
	}
}
