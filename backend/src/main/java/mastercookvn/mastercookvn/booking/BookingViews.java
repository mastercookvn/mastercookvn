package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.accounts.AccountDtos.CustomerView;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.booking.BookingDtos.BookingWarning;
import mastercookvn.mastercookvn.booking.BookingDtos.MealDishView;
import mastercookvn.mastercookvn.booking.BookingDtos.MealServiceView;
import mastercookvn.mastercookvn.booking.BookingDtos.MealSummary;
import mastercookvn.mastercookvn.booking.BookingDtos.MealView;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderSummary;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderView;
import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;
import mastercookvn.mastercookvn.booking.BookingDtos.SurveyAnswerInput;
import mastercookvn.mastercookvn.booking.BookingDtos.SurveyView;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.ContractRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.BookingRules;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Loads the parts of meals in batches and maps orders and meals to their API views. */
@Component
@Profile("!api-review")
class BookingViews {
	private final MealRepository mealRepository;

	private final MealDishRepository dishRepository;

	private final MealServiceRepository serviceRepository;

	private final MealPriceRepository priceRepository;

	private final SiteSurveyRepository surveyRepository;

	private final SurveyAnswerRepository answerRepository;

	private final ContractRepository contractRepository;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	BookingViews(MealRepository mealRepository, MealDishRepository dishRepository,
			MealServiceRepository serviceRepository, MealPriceRepository priceRepository,
			SiteSurveyRepository surveyRepository, SurveyAnswerRepository answerRepository,
			ContractRepository contractRepository) {
		this.mealRepository = mealRepository;
		this.dishRepository = dishRepository;
		this.serviceRepository = serviceRepository;
		this.priceRepository = priceRepository;
		this.surveyRepository = surveyRepository;
		this.answerRepository = answerRepository;
		this.contractRepository = contractRepository;
	}


	MealParts parts(Collection<Meal> meals) {
		List<UUID> mealIds = meals.stream().map(Meal::getId).toList();
		if (mealIds.isEmpty()) {
			return new MealParts(Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
		}
		Map<UUID, List<MealDish>> dishes = dishRepository.findByMealIds(mealIds).stream()
				.collect(Collectors.groupingBy(line -> line.getMeal().getId()));
		Map<UUID, List<MealService>> services = serviceRepository.findByMealIds(mealIds).stream()
				.collect(Collectors.groupingBy(line -> line.getMeal().getId()));
		Map<UUID, MealPrice> prices = priceRepository.findByMealIdIn(mealIds).stream()
				.collect(Collectors.toMap(price -> price.getMeal().getId(), Function.identity()));
		Map<UUID, SiteSurvey> surveys = surveyRepository.findByMealIdIn(mealIds).stream()
				.collect(Collectors.toMap(survey -> survey.getMeal().getId(), Function.identity()));
		Map<UUID, List<SurveyAnswer>> answers = surveys.isEmpty()
				? Map.of()
				: answerRepository.findBySurveyIds(surveys.values().stream().map(SiteSurvey::getId).toList()).stream()
						.collect(Collectors.groupingBy(answer -> answer.getSurvey().getId()));
		return new MealParts(dishes, services, prices, surveys, answers);
	}


	OrderView orderView(Order order, BookingRules rules, boolean showPrices) {
		List<Meal> meals = mealRepository.findByOrderIds(List.of(order.getId()));
		MealParts parts = parts(meals);
		List<MealView> mealViews = meals.stream().map(meal -> mealView(meal, parts, showPrices)).toList();
		BigDecimal total = meals.stream().map(meal -> parts.prices().get(meal.getId()))
				.map(price -> price == null ? BigDecimal.ZERO : price.getTotal())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		UUID contractId = contractIds(List.of(order.getId())).get(order.getId());
		Customer customer = order.getCustomer();
		return new OrderView(order.getId(), order.getCode(),
				new CustomerView(customer.getId(), customer.getName(), customer.getPhone(),
						customer.getContactAddress(), customer.getNotes()),
				order.getCreatedBy().getId(), ApiTypes.OrderChannel.valueOf(order.getChannel().name()),
				ApiTypes.OrderStatus.valueOf(order.getStatus().name()), order.getCreatedAt(), order.getNotes(),
				order.getRejectionReason(), order.getTemporaryHoldExpiresAt(), contractId, mealViews,
				showPrices ? total : null, dishCountWarnings(meals, parts, rules));
	}


	MealView mealView(Meal meal, MealParts parts, boolean showSensitive) {
		List<MealDishView> dishes = parts.dishes().getOrDefault(meal.getId(), List.of()).stream()
				.map(line -> new MealDishView(line.getDish().getId(), line.getDishNameSnapshot(),
						showSensitive ? line.getStandardUnitPriceSnapshot() : null))
				.toList();
		List<MealServiceView> services = parts.services().getOrDefault(meal.getId(), List.of()).stream()
				.map(line -> new MealServiceView(line.getService().getId(), line.getNameSnapshot(),
						line.getUnitSnapshot(), line.getQuantity(), showSensitive ? line.getUnitPriceSnapshot() : null))
				.toList();
		MealPrice price = parts.prices().get(meal.getId());
		SiteSurvey survey = parts.surveys().get(meal.getId());
		return new MealView(meal.getId(), meal.getOrder().getId(), meal.getEventType(), meal.getAddress(),
				meal.getStartsAt(), meal.getEndsAt(), meal.getEquipmentStartsAt(), meal.getEquipmentEndsAt(),
				meal.getOriginalServingTables(), meal.getServingTables(), meal.getSetupTables(),
				meal.getSetupChairs(), apiStaff(meal.getPlannedStaffByPosition()),
				showSensitive ? meal.getContactName() : null, showSensitive ? meal.getContactPhone() : null,
				showSensitive ? meal.getNotes() : null, ApiTypes.MealStatus.valueOf(meal.getStatus().name()),
				meal.getStatusUpdatedBy() == null ? null : meal.getStatusUpdatedBy().getId(),
				meal.getStatusUpdatedAt(), dishes, services, showSensitive && price != null ? priceView(price) : null,
				survey == null || !showSensitive
						? null
						: surveyView(survey, parts.answers().getOrDefault(survey.getId(), List.of()), price));
	}


	MealSummary mealSummary(Meal meal, UUID contractId) {
		return new MealSummary(meal.getId(), meal.getOrder().getId(), contractId, meal.getEventType(),
				meal.getAddress(), meal.getStartsAt(), meal.getEndsAt(),
				ApiTypes.MealStatus.valueOf(meal.getStatus().name()), meal.getServingTables(), meal.getSetupTables(),
				apiStaff(meal.getPlannedStaffByPosition()));
	}


	List<OrderSummary> orderSummaries(List<Order> orders, boolean showPrices) {
		List<UUID> orderIds = orders.stream().map(Order::getId).toList();
		if (orderIds.isEmpty()) {
			return List.of();
		}
		Map<UUID, Long> mealCounts = mealRepository.findByOrderIds(orderIds).stream()
				.collect(Collectors.groupingBy(meal -> meal.getOrder().getId(), Collectors.counting()));
		Map<UUID, BigDecimal> totals = priceRepository.orderValues(orderIds).stream()
				.collect(Collectors.toMap(OrderValue::orderId, OrderValue::total));
		Map<UUID, UUID> contracts = contractIds(orderIds);
		return orders.stream()
				.map(order -> new OrderSummary(order.getId(), order.getCode(), order.getCustomer().getId(),
						order.getCustomer().getName(), order.getCustomer().getPhone(),
						ApiTypes.OrderChannel.valueOf(order.getChannel().name()),
						ApiTypes.OrderStatus.valueOf(order.getStatus().name()), order.getCreatedAt(),
						mealCounts.getOrDefault(order.getId(), 0L).intValue(), order.getFirstMealAt(),
						showPrices ? totals.getOrDefault(order.getId(), BigDecimal.ZERO) : null,
						contracts.get(order.getId())))
				.toList();
	}


	Map<UUID, UUID> contractIds(Collection<UUID> orderIds) {
		if (orderIds.isEmpty()) {
			return Map.of();
		}
		return contractRepository.findByOrderIdIn(orderIds).stream()
				.collect(Collectors.toMap(contract -> contract.getOrder().getId(), Contract::getId));
	}


	static SurveyView surveyView(SiteSurvey survey, List<SurveyAnswer> answers, MealPrice price) {
		return new SurveyView(survey.getId(), survey.getMeal().getId(), survey.getDistanceKm(), survey.getNotes(),
				answers.stream()
						.map(answer -> new SurveyAnswerInput(answer.getSortOrder(), answer.getQuestion(),
								answer.getAnswer()))
						.toList(),
				price == null ? null : price.getDeliveryFee(), survey.getRecordedBy().getId(), survey.getRecordedAt());
	}


	static PriceBreakdown priceView(MealPrice price) {
		return new PriceBreakdown(price.getDishAmount(), price.getServiceAmount(), price.getDeliveryFee(),
				price.getSurcharge(), price.getSurchargeReason(), price.getHolidaySurcharge(), price.getTaxRate(), price.getTaxAmount(),
				price.getRoundingDifference(), price.getTotal());
	}


	static Map<ApiTypes.StaffPosition, Integer> apiStaff(Map<StaffPosition, Integer> staff) {
		Map<ApiTypes.StaffPosition, Integer> result = new EnumMap<>(ApiTypes.StaffPosition.class);
		staff.forEach((position, quantity) -> result.put(ApiTypes.StaffPosition.valueOf(position.name()), quantity));
		return result;
	}


	/** Custom menus below the recommended dish count (TS01) are flagged for the consultant; sets are not. */
	private static List<BookingWarning> dishCountWarnings(List<Meal> meals, MealParts parts, BookingRules rules) {
		List<BookingWarning> warnings = new ArrayList<>();
		for (int index = 0; index < meals.size(); index++) {
			Meal meal = meals.get(index);
			int dishCount = parts.dishes().getOrDefault(meal.getId(), List.of()).size();
			if (meal.getStatus() != MealStatus.CANCELLED && meal.getMenuSet() == null
					&& dishCount < rules.recommendedDishCount()) {
				warnings.add(MealDrafts.dishCountWarning(index, meal.getId(), rules));
			}
		}
		return warnings;
	}


	record MealParts(Map<UUID, List<MealDish>> dishes, Map<UUID, List<MealService>> services,
			Map<UUID, MealPrice> prices, Map<UUID, SiteSurvey> surveys, Map<UUID, List<SurveyAnswer>> answers) {
		MealParts {
			dishes = new HashMap<>(dishes);
			services = new HashMap<>(services);
			prices = new HashMap<>(prices);
			surveys = new HashMap<>(surveys);
			answers = new HashMap<>(answers);
		}
	}
}
