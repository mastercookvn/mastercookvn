package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;
import static mastercookvn.mastercookvn.catalog.CatalogVisibility.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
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
public class MenuCatalogService {
	private static final Set<String> SORT_FIELDS = Set.of("name");

	private final MenuSetRepository menus;

	private final MenuSetMembership memberships;

	private final DishDetails details;

	public MenuCatalogService(MenuSetRepository menus, MenuSetMembership memberships, DishDetails details) {
		this.menus = menus;
		this.memberships = memberships;
		this.details = details;
	}


	public PageResponse<MenuSetView> menuSets(String q, Boolean available, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), SORT_FIELDS);
		Page<MenuSet> found = menus.search(SearchPatterns.contains(q), visibleState(available), pageable);
		Map<UUID, List<Dish>> grouped = memberships
				.dishesByMenuSet(found.getContent().stream().map(MenuSet::getId).toList());
		return PageQueries.toResponse(found,
				menuSet -> view(menuSet, grouped.getOrDefault(menuSet.getId(), List.of())));
	}


	public MenuSetView menuSet(UUID menuSetId) {
		MenuSet menuSet = menus.findById(menuSetId).filter(found -> found.isAvailable() || viewerIsManager())
				.orElseThrow(MenuSetNotFoundException::new);
		return view(menuSet, memberships.dishesByMenuSet(List.of(menuSetId)).getOrDefault(menuSetId, List.of()));
	}


	public MenuSetView createMenuSet(MenuSetInput request) {
		List<Dish> selected = memberships.lockDishes(request.dishIds());
		validateDishes(selected, Set.of(), request.available());
		MenuSet menuSet = new MenuSet();
		apply(menuSet, request);
		MenuSet saved = menus.save(menuSet);
		memberships.save(saved, selected);
		return view(saved, selected);
	}


	public MenuSetView updateMenuSet(UUID menuSetId, MenuSetInput request) {
		List<Dish> selected = memberships.lockDishes(request.dishIds());
		MenuSet menuSet = menus.findByIdForUpdate(menuSetId).orElseThrow(MenuSetNotFoundException::new);
		validateDishes(selected, Set.copyOf(memberships.currentDishIds(menuSetId)), request.available());
		apply(menuSet, request);
		MenuSet saved = menus.save(menuSet);
		memberships.replace(saved, selected);
		return view(saved, selected);
	}


	void deactivateForCategory(UUID categoryId) {
		menus.deactivateContainingCategory(categoryId);
	}


	List<MenuSetReference> deactivateForDish(UUID dishId) {
		menus.deactivateContainingDish(dishId);
		return memberships.referencesForDish(dishId);
	}


	private static void validateDishes(List<Dish> dishes, Set<UUID> currentDishIds, boolean available) {
		for (Dish dish : dishes) {
			if (!isServing(dish) && !currentDishIds.contains(dish.getId())) {
				throw new UnavailableDishInMenuSetException();
			}
			if (!isServing(dish) && available) {
				throw new MenuSetHasUnavailableDishException();
			}
		}
	}


	private static void apply(MenuSet menuSet, MenuSetInput request) {
		menuSet.setName(request.name().strip());
		menuSet.setDescription(request.description() == null || request.description().isBlank()
				? null
				: request.description().strip());
		menuSet.setAvailable(request.available());
	}


	private MenuSetView view(MenuSet menuSet, List<Dish> dishes) {
		BigDecimal price = dishes.stream().map(Dish::getStandardPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
		return new MenuSetView(menuSet.getId(), menuSet.getName(), menuSet.getDescription(), menuSet.isAvailable(),
				dishes.stream().map(dish -> details.view(dish, null)).toList(), price);
	}
}
