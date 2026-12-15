package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingDtos.BookingWarning;
import mastercookvn.mastercookvn.booking.BookingDtos.MealInput;
import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;
import mastercookvn.mastercookvn.booking.BookingDtos.ServiceSelection;
import mastercookvn.mastercookvn.booking.BookingPricing.ServiceLine;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishRepository;
import mastercookvn.mastercookvn.catalog.MenuSet;
import mastercookvn.mastercookvn.catalog.MenuSetDishRepository;
import mastercookvn.mastercookvn.catalog.MenuSetRepository;
import mastercookvn.mastercookvn.catalog.Service;
import mastercookvn.mastercookvn.catalog.ServiceRepository;
import mastercookvn.mastercookvn.settings.BookingRules;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Validates requested meals against the booking rules and the current catalog (UC-DT-01, UC-DT-02) and prices them
 * from current standard prices. A set counts as the sum of its dishes. Delivery fee and surcharge are added later by
 * the site survey.
 */
@Component
@Profile("!api-review")
class MealDrafts {
	private static final String DISH_COUNT_BELOW_RECOMMENDED = "DISH_COUNT_BELOW_RECOMMENDED";

	private final DishRepository dishRepository;

	private final MenuSetRepository menuSetRepository;

	private final MenuSetDishRepository menuSetDishRepository;

	private final ServiceRepository serviceRepository;

	private final BusinessClock clock;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	MealDrafts(DishRepository dishRepository, MenuSetRepository menuSetRepository,
			MenuSetDishRepository menuSetDishRepository, ServiceRepository serviceRepository, BusinessClock clock) {
		this.dishRepository = dishRepository;
		this.menuSetRepository = menuSetRepository;
		this.menuSetDishRepository = menuSetDishRepository;
		this.serviceRepository = serviceRepository;
		this.clock = clock;
	}


	/**
	 * @param lockDishes share-lock the chosen dishes until the transaction ends, so a dish cannot be discontinued
	 *                   while an order containing it is saved
	 */
	List<MealDraft> resolve(List<MealInput> inputs, BookingRules rules, boolean lockDishes) {
		LocalDate today = clock.now().atZoneSameInstant(BusinessClock.ZONE).toLocalDate();
		Map<Integer, MenuSet> menuSets = new HashMap<>();
		Map<Integer, List<UUID>> dishIdsByMeal = new HashMap<>();
		for (int index = 0; index < inputs.size(); index++) {
			MealInput input = inputs.get(index);
			checkSchedule(index, input, today, rules);
			checkTables(index, input, rules);
			checkSelection(index, input);
			if (input.menuSetId() == null) {
				dishIdsByMeal.put(index, input.dishIds());
			} else {
				MenuSet menuSet = availableMenuSet(index, input.menuSetId());
				menuSets.put(index, menuSet);
				dishIdsByMeal.put(index, menuSetDishRepository.findWithDishByMenuSetIdIn(List.of(menuSet.getId()))
						.stream().map(item -> item.getDish().getId()).toList());
			}
		}
		Map<UUID, Dish> dishes = dishes(dishIdsByMeal.values(), lockDishes);
		List<UUID> serviceIds = inputs.stream()
				.flatMap(input -> input.services().stream().map(ServiceSelection::serviceId)).distinct().toList();
		Map<UUID, Service> services = serviceIds.isEmpty()
				? Map.of()
				: serviceRepository.findByIdIn(serviceIds).stream()
						.collect(Collectors.toMap(Service::getId, Function.identity()));
		List<MealDraft> drafts = new ArrayList<>();
		for (int index = 0; index < inputs.size(); index++) {
			MenuSet menuSet = menuSets.get(index);
			drafts.add(new MealDraft(index, inputs.get(index), menuSet,
					mealDishes(index, dishIdsByMeal.get(index), dishes, menuSet != null),
					mealServices(index, inputs.get(index), services)));
		}
		return drafts;
	}


	static List<BookingWarning> warnings(List<MealDraft> drafts, BookingRules rules) {
		return drafts.stream()
				.filter(draft -> draft.menuSet() == null && draft.dishes().size() < rules.recommendedDishCount())
				.map(draft -> dishCountWarning(draft.index(), null, rules)).toList();
	}


	static BookingWarning dishCountWarning(int index, UUID mealId, BookingRules rules) {
		return new BookingWarning(DISH_COUNT_BELOW_RECOMMENDED, index, mealId, "Bữa " + (index + 1)
				+ ": thực đơn tự chọn có ít hơn " + rules.recommendedDishCount() + " món khuyến nghị.");
	}


	private static void checkSchedule(int index, MealInput input, LocalDate today, BookingRules rules) {
		if (!input.endsAt().isAfter(input.startsAt())) {
			throw new MealTimeRangeInvalidException(index);
		}
		LocalDate mealDate = input.startsAt().atZoneSameInstant(BusinessClock.ZONE).toLocalDate();
		long daysAhead = ChronoUnit.DAYS.between(today, mealDate);
		if (daysAhead < rules.minimumAdvanceBookingDays() || daysAhead > rules.maximumAdvanceBookingDays()) {
			throw new BookingDateOutOfRangeException(index, rules.minimumAdvanceBookingDays(),
					rules.maximumAdvanceBookingDays());
		}
	}


	private static void checkTables(int index, MealInput input, BookingRules rules) {
		if (input.servingTables() < rules.minimumServingTables()) {
			throw new ServingTablesBelowMinimumException(index, rules.minimumServingTables());
		}
		if (input.setupTables() > input.servingTables()) {
			throw new SetupTablesExceedServingTablesException(index);
		}
	}


	/** Exactly one of a set or a non-empty custom dish list, and no dish or service chosen twice. */
	private static void checkSelection(int index, MealInput input) {
		boolean hasMenuSet = input.menuSetId() != null;
		boolean hasDishes = input.dishIds() != null && !input.dishIds().isEmpty();
		if (hasMenuSet == hasDishes) {
			throw new MenuSelectionInvalidException(index);
		}
		Set<UUID> serviceIds = input.services().stream().map(ServiceSelection::serviceId)
				.collect(Collectors.toSet());
		boolean duplicateDish = hasDishes && new HashSet<>(input.dishIds()).size() != input.dishIds().size();
		if (duplicateDish || serviceIds.size() != input.services().size()) {
			throw new DuplicateMealItemException(index);
		}
	}


	private MenuSet availableMenuSet(int index, UUID menuSetId) {
		return menuSetRepository.findById(menuSetId).filter(MenuSet::isAvailable)
				.orElseThrow(() -> new MenuSetUnavailableException(index));
	}


	/** A set with no dishes or with a discontinued dish cannot be ordered. */
	private static List<Dish> mealDishes(int index, List<UUID> dishIds, Map<UUID, Dish> dishes, boolean fromMenuSet) {
		List<Dish> mealDishes = new ArrayList<>();
		for (UUID dishId : dishIds) {
			Dish dish = dishes.get(dishId);
			if (dish == null || !dish.isAvailable()) {
				throw fromMenuSet ? new MenuSetUnavailableException(index) : new DishUnavailableException(index);
			}
			mealDishes.add(dish);
		}
		if (mealDishes.isEmpty()) {
			throw new MenuSetUnavailableException(index);
		}
		return mealDishes;
	}


	private static List<ServiceChoice> mealServices(int index, MealInput input, Map<UUID, Service> services) {
		List<ServiceChoice> choices = new ArrayList<>();
		for (ServiceSelection selection : input.services()) {
			Service service = services.get(selection.serviceId());
			if (service == null || !service.isActive()) {
				throw new ServiceUnavailableException(index);
			}
			choices.add(new ServiceChoice(service, selection.quantity()));
		}
		return choices;
	}


	private Map<UUID, Dish> dishes(Collection<List<UUID>> dishIdsByMeal, boolean lock) {
		List<UUID> ids = dishIdsByMeal.stream().flatMap(List::stream).distinct().toList();
		List<Dish> found = lock ? dishRepository.findWithCategoryForShareByIdIn(ids) : dishRepository.findByIdIn(ids);
		return found.stream().collect(Collectors.toMap(Dish::getId, Function.identity()));
	}


	record ServiceChoice(Service service, BigDecimal quantity) {
	}


	record MealDraft(int index, MealInput input, MenuSet menuSet, List<Dish> dishes, List<ServiceChoice> services) {
		MealDraft {
			dishes = List.copyOf(dishes);
			services = List.copyOf(services);
		}


		/** Price before the site survey: no delivery fee or agreed surcharge yet. */
		PriceBreakdown price(BookingRules rules) {
			BigDecimal dishAmount = BookingPricing.dishAmount(dishes.stream().map(Dish::getStandardPrice).toList(),
					input.servingTables());
			BigDecimal serviceAmount = BookingPricing.serviceAmount(services.stream()
					.map(choice -> new ServiceLine(choice.service().getUnitPrice(), choice.quantity())).toList());
			return BookingPricing.price(
					new MealCharges(dishAmount, serviceAmount, BigDecimal.ZERO, BigDecimal.ZERO, null, BigDecimal.ZERO),
					rules.taxRate(), rules.moneyRoundingUnit());
		}
	}
}
