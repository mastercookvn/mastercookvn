package mastercookvn.mastercookvn.catalog;

import static java.util.stream.Collectors.*;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;

@Lazy
@org.springframework.stereotype.Service
@Profile("!api-review")
public class MenuSetMembership {
	private final DishCategoryRepository categories;

	private final DishRepository dishes;

	private final MenuSetDishRepository memberships;

	public MenuSetMembership(DishCategoryRepository categories, DishRepository dishes,
			MenuSetDishRepository memberships) {
		this.categories = categories;
		this.dishes = dishes;
		this.memberships = memberships;
	}


	List<Dish> lockDishes(List<UUID> dishIds) {
		if (new HashSet<>(dishIds).size() != dishIds.size()) {
			throw new DuplicateMenuSetDishException();
		}
		List<UUID> categoryIds = dishes.findCategoryIdsByIdIn(dishIds);
		if (!categoryIds.isEmpty()) {
			categories.findForShareByIdIn(categoryIds);
		}
		Map<UUID, Dish> found = dishes.findWithCategoryForShareByIdIn(dishIds).stream()
				.collect(toMap(Dish::getId, Function.identity()));
		return dishIds.stream().map(dishId -> {
			Dish dish = found.get(dishId);
			if (dish == null) {
				throw new DishNotFoundException();
			}
			return dish;
		}).toList();
	}


	void save(MenuSet menuSet, List<Dish> selected) {
		for (int position = 0; position < selected.size(); position++) {
			Dish dish = selected.get(position);
			MenuSetDish item = new MenuSetDish();
			item.setId(new MenuSetDish.Key(menuSet.getId(), dish.getId()));
			item.setMenuSet(menuSet);
			item.setDish(dish);
			item.setSortOrder(position);
			memberships.save(item);
		}
	}


	void replace(MenuSet menuSet, List<Dish> selected) {
		memberships.deleteByMenuSetId(menuSet.getId());
		save(menuSet, selected);
	}


	Map<UUID, List<Dish>> dishesByMenuSet(Collection<UUID> menuSetIds) {
		if (menuSetIds.isEmpty()) {
			return Map.of();
		}
		return memberships.findWithDishByMenuSetIdIn(menuSetIds).stream().collect(groupingBy(
				item -> item.getId().menuSetId(), LinkedHashMap::new, mapping(MenuSetDish::getDish, toList())));
	}


	List<UUID> currentDishIds(UUID menuSetId) {
		return memberships.findDishIdsByMenuSetId(menuSetId);
	}


	List<CatalogDtos.MenuSetReference> referencesForDish(UUID dishId) {
		return memberships.findWithMenuSetByDishId(dishId).stream().map(MenuSetDish::getMenuSet).map(
				menuSet -> new CatalogDtos.MenuSetReference(menuSet.getId(), menuSet.getName(), menuSet.isAvailable()))
				.toList();
	}
}
