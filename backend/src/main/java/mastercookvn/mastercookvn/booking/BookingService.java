package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

/**
 * Booking use cases (UC-DT-01 to UC-DT-06). Order creation, lookup, meal planning and order decisions live in
 * separate services; acceptance issues the contract through {@code ContractIssuance}.
 */
@Service
@Profile("!api-review")
public class BookingService implements BookingOperations {
	private final OrderCreationService creation;

	private final OrderQueryService queries;

	private final MealPlanningService planning;

	private final OrderDecisionService decisions;

	// Lazy: the DB-free api profile test context starts without repository beans.
	@Lazy
	public BookingService(OrderCreationService creation, OrderQueryService queries, MealPlanningService planning,
			OrderDecisionService decisions) {
		this.creation = creation;
		this.queries = queries;
		this.planning = planning;
		this.decisions = decisions;
	}


	@Override
	public EstimateView estimate(EstimateInput request) {
		return creation.estimate(request);
	}


	@Override
	public OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request) {
		return creation.createOrder(idempotencyKey, request);
	}


	@Override
	public OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request) {
		return creation.createOnBehalf(idempotencyKey, request);
	}


	@Override
	public PageResponse<OrderSummary> orders(OrderStatus status, LocalDate mealFrom, LocalDate mealTo, String q, UUID customerId, PageQuery page) {
		return queries.orders(status, mealFrom, mealTo, q, customerId, page);
	}


	@Override
	public OrderView order(UUID orderId) {
		return queries.order(orderId);
	}


	@Override
	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		return queries.meals(from, to, status, page);
	}


	@Override
	public MealView meal(UUID mealId) {
		return queries.meal(mealId);
	}


	@Override
	public SurveyView survey(UUID mealId, SurveyInput request) {
		return planning.survey(mealId, request);
	}


	@Override
	public MealView resourcePlan(UUID mealId, ResourcePlanInput request) {
		return planning.resourcePlan(mealId, request);
	}


	@Override
	public AvailabilityView availability(UUID orderId) {
		return decisions.availability(orderId);
	}


	@Override
	public OrderView accept(UUID orderId, UUID idempotencyKey) {
		return decisions.accept(orderId, idempotencyKey);
	}


	@Override
	public OrderView reject(UUID orderId, RejectOrder request) {
		return decisions.reject(orderId, request);
	}
}
