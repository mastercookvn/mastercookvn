package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.*;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumDrafts {
	private final EntityManager entities;

	private final BookingMealViews meals;

	private final AddendumPricing pricing;

	private final Validator validator;

	public AddendumDrafts(EntityManager entities, BookingMealViews meals, AddendumPricing pricing,
			Validator validator) {
		this.entities = entities;
		this.meals = meals;
		this.pricing = pricing;
		this.validator = validator;
	}


	public Draft prepare(Contract contract, UUID mealId, AddendumInput input) {
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new BookingConflictException("Nội dung phụ lục không hợp lệ.");
		}
		var meal = requireMeal(contract, mealId);
		var current = meals.views(List.of(meal), true).getFirst();
		var before = new AddendumMealContent(current.servingTables(), current.dishes(), current.price());
		int tables = input.servingTables() == null ? before.servingTables() : input.servingTables();
		pricing.requireDeadlines(contract, meal, input);
		var dishes = replacements(before.dishes(), input.dishReplacements());
		if (tables == before.servingTables() && dishes.equals(before.dishes())) {
			throw new BookingConflictException("Phụ lục phải có thay đổi.");
		}
		var after = new AddendumMealContent(tables, dishes, pricing.quote(contract, meal, tables, dishes));
		var difference = after.price().total().subtract(before.price().total());
		var extra = tables - before.servingTables() > 3
				? difference.max(BigDecimal.ZERO).multiply(new BigDecimal("0.5")).setScale(0, RoundingMode.CEILING)
				: BigDecimal.ZERO;
		return new Draft(before, after, difference, extra, input.reason().strip());
	}


	public AddendumMealContent current(Meal meal) {
		var view = meals.views(List.of(meal), true).getFirst();
		return new AddendumMealContent(view.servingTables(), view.dishes(), view.price());
	}


	private Meal requireMeal(Contract contract, UUID id) {
		var meal = entities.find(Meal.class, id);
		if (meal == null || !meal.getOrder().getId().equals(contract.getOrder().getId())) {
			throw new BookingNotFoundException();
		}
		if (contract.getStatus() != ContractStatus.ACTIVE || meal.getStatus() != MealStatus.CONFIRMED) {
			throw new BookingConflictException("Chỉ điều chỉnh bữa đã xác nhận của hợp đồng đang hiệu lực.");
		}
		return meal;
	}


	private List<BookingDtos.MealDishView> replacements(List<BookingDtos.MealDishView> before,
			List<DishReplacement> replacements) {
		var result = new ArrayList<>(before);
		var originals = new HashSet<UUID>();
		for (var replacement : replacements) {
			int index = java.util.stream.IntStream.range(0, result.size())
					.filter(i -> result.get(i).dishId().equals(replacement.originalDishId())).findFirst().orElse(-1);
			if (index < 0 || !originals.add(replacement.originalDishId())) {
				throw new BookingConflictException("Món thay phải thuộc thực đơn hiện tại và không được trùng.");
			}
			Dish dish = replacementDish(replacement.replacementDishId());
			result.set(index,
					new BookingDtos.MealDishView(dish.getId(), dish.getName(), replacement.agreedStandardPrice()));
		}
		if (result.stream().map(BookingDtos.MealDishView::dishId).distinct().count() != result.size()) {
			throw new BookingConflictException("Thực đơn không được có món trùng.");
		}
		return List.copyOf(result);
	}


	private Dish replacementDish(UUID id) {
		var dish = entities.find(Dish.class, id);
		if (dish == null || !dish.isAvailable() || !dish.getCategory().isActive()) {
			throw new BookingConflictException("Món thay thế không còn phục vụ.");
		}
		return dish;
	}

	public record Draft(AddendumMealContent before, AddendumMealContent after, BigDecimal difference, BigDecimal extra,
			String reason) {
	}
}
