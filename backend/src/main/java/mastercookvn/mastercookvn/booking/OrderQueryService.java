package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Requester;
import mastercookvn.mastercookvn.accounts.RequesterLookup;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.booking.BookingDtos.MealSummary;
import mastercookvn.mastercookvn.booking.BookingDtos.MealView;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderSummary;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderView;
import mastercookvn.mastercookvn.persistence.DomainTypes;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import mastercookvn.mastercookvn.settings.BookingSettings;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Order and meal lookup (UC-DT-06). Customers see only orders of their own profile; a record of another customer is
 * reported as not found. Staff without the consultant or accountant role do not see prices or customer contact
 * details of meals.
 */
@Service
@Profile("!api-review")
public class OrderQueryService {
	private static final Map<String, String> ORDER_SORT_FIELDS = Map.of("createdAt", "createdAt", "code", "code",
			"firstMealAt", "firstMealAt");

	private static final Map<String, String> MEAL_SORT_FIELDS = Map.of("startsAt", "startsAt");

	private static final UUID NO_CUSTOMER = new UUID(0, 0);

	private final OrderRepository orderRepository;

	private final MealRepository mealRepository;

	private final BookingViews views;

	private final BookingSettings settings;

	private final RequesterLookup requesters;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public OrderQueryService(OrderRepository orderRepository, MealRepository mealRepository, BookingViews views,
			BookingSettings settings, RequesterLookup requesters) {
		this.orderRepository = orderRepository;
		this.mealRepository = mealRepository;
		this.views = views;
		this.settings = settings;
		this.requesters = requesters;
	}


	@Transactional(readOnly = true)
	public PageResponse<OrderSummary> orders(ApiTypes.OrderStatus status, LocalDate mealFrom, LocalDate mealTo,
			String q, UUID customerId, PageQuery page) {
		Requester requester = requesters.current();
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.desc("createdAt"), ORDER_SORT_FIELDS);
		UUID scopedCustomer = requester.isInternal() ? customerId : ownCustomer(requester);
		Page<Order> found = orderRepository.search(
				status == null ? null : DomainTypes.OrderStatus.valueOf(status.name()), scopedCustomer,
				requester.isInternal() ? SearchPatterns.contains(q) : null,
				mealFrom == null ? null : BusinessClock.startOf(mealFrom),
				mealTo == null ? null : BusinessClock.startOf(mealTo.plusDays(1)), pageable);
		return new PageResponse<>(views.orderSummaries(found.getContent(), true), found.getNumber(), found.getSize(),
				found.getTotalElements(), found.getTotalPages(), found.hasNext());
	}


	@Transactional(readOnly = true)
	public OrderView order(UUID orderId) {
		Requester requester = requesters.current();
		Order order = orderRepository.findWithCustomerById(orderId)
				.filter(found -> requester.canSeeCustomer(found.getCustomer().getId()))
				.orElseThrow(OrderNotFoundException::new);
		return views.orderView(order, settings.current(), true);
	}


	@Transactional(readOnly = true)
	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, ApiTypes.MealStatus status,
			PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("startsAt"), MEAL_SORT_FIELDS);
		Page<Meal> found = mealRepository.search(BusinessClock.startOf(from), BusinessClock.startOf(to.plusDays(1)),
				status == null ? null : DomainTypes.MealStatus.valueOf(status.name()), pageable);
		Map<UUID, UUID> contracts = views
				.contractIds(found.getContent().stream().map(meal -> meal.getOrder().getId()).distinct().toList());
		return PageQueries.toResponse(found,
				meal -> views.mealSummary(meal, contracts.get(meal.getOrder().getId())));
	}


	@Transactional(readOnly = true)
	public MealView meal(UUID mealId) {
		Requester requester = requesters.current();
		Meal meal = mealRepository.findWithOrderById(mealId)
				.filter(found -> requester.canSeeCustomer(found.getOrder().getCustomer().getId()))
				.orElseThrow(MealNotFoundException::new);
		boolean showSensitive = !requester.isInternal() || requester.hasAnyRole(RoleCode.CONSULTANT, RoleCode.ACCOUNTANT);
		return views.mealView(meal, views.parts(List.of(meal)), showSensitive);
	}


	private static UUID ownCustomer(Requester requester) {
		// A customer account without a linked profile owns no orders: an id that matches nothing gives an empty page.
		return requester.customerId() == null ? NO_CUSTOMER : requester.customerId();
	}
}
