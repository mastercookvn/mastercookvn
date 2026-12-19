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

	private final BookingPreparation preparation;

	public BookingService(@Lazy BookingEstimates estimates, @Lazy BookingSubmission submission,
			@Lazy BookingQueries queries, @Lazy BookingPreparation preparation) {
		this.estimates = estimates;
		this.submission = submission;
		this.queries = queries;
		this.preparation = preparation;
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


	@Transactional
	public PageResponse<OrderSummary> orders(OrderFilter filter, PageQuery page) {
		return queries.orders(filter, page);
	}


	@Transactional
	public OrderView order(UUID orderId) {
		return queries.order(orderId);
	}


	@Transactional
	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		return queries.meals(from, to, status, page);
	}


	@Transactional
	public MealView meal(UUID mealId) {
		return queries.meal(mealId);
	}


	@Transactional
	public SurveyView survey(UUID mealId, SurveyInput request) {
		return preparation.survey(mealId, request);
	}


	@Transactional
	public MealView resourcePlan(UUID mealId, ResourcePlanInput request) {
		preparation.resourcePlan(mealId, request);
		return queries.meal(mealId);
	}


	@Transactional
	public AvailabilityView availability(UUID orderId) {
		return preparation.availability(orderId);
	}


	@Transactional
	public OrderView accept(UUID orderId, UUID idempotencyKey,
			mastercookvn.mastercookvn.contracts.ContractDtos.IssueContractInput request) {
		preparation.accept(orderId, idempotencyKey, request);
		return queries.order(orderId);
	}


	@Transactional
	public OrderView reject(UUID orderId, RejectOrder request) {
		preparation.reject(orderId, request);
		return queries.order(orderId);
	}
}
