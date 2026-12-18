package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Service
@Lazy
@Profile("!api-review")
public class BookingService implements BookingOperations {
	private final BookingEstimates estimates;

	private final BookingSubmission submission;

	private final BookingQueries queries;

	public BookingService(@Lazy BookingEstimates estimates, @Lazy BookingSubmission submission,
			@Lazy BookingQueries queries) {
		this.estimates = estimates;
		this.submission = submission;
		this.queries = queries;
	}


	@Transactional(readOnly = true)
	public EstimateView estimate(EstimateInput request) {
		return estimates.estimate(request);
	}


	@Transactional
	public OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request) {
		return queries.order(submission.customer(idempotencyKey, request));
	}


	@Transactional
	public OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request) {
		return queries.order(submission.onBehalf(idempotencyKey, request));
	}


	@Transactional(readOnly = true)
	public PageResponse<OrderSummary> orders(OrderFilter filter, PageQuery page) {
		return queries.orders(filter, page);
	}


	@Transactional(readOnly = true)
	public OrderView order(UUID orderId) {
		return queries.order(orderId);
	}


	@Transactional(readOnly = true)
	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		return queries.meals(from, to, status, page);
	}


	@Transactional(readOnly = true)
	public MealView meal(UUID mealId) {
		return queries.meal(mealId);
	}


	public SurveyView survey(UUID mealId, SurveyInput request) {
		throw new NotImplementedException();
	}


	public MealView resourcePlan(UUID mealId, ResourcePlanInput request) {
		throw new NotImplementedException();
	}


	public AvailabilityView availability(UUID orderId) {
		throw new NotImplementedException();
	}


	public OrderView accept(UUID orderId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	public OrderView reject(UUID orderId, RejectOrder request) {
		throw new NotImplementedException();
	}
}
