package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Service
@Profile("api-review")
public class ReviewBookingOperations implements BookingOperations {
	@Override
	public EstimateView estimate(EstimateInput request) {
		throw new NotImplementedException();
	}


	@Override
	public OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request) {
		throw new NotImplementedException();
	}


	@Override
	public OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<OrderSummary> orders(OrderStatus status, LocalDate mealFrom, LocalDate mealTo, String q, UUID customerId, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public OrderView order(UUID orderId) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public MealView meal(UUID mealId) {
		throw new NotImplementedException();
	}


	@Override
	public SurveyView survey(UUID mealId, SurveyInput request) {
		throw new NotImplementedException();
	}


	@Override
	public MealView resourcePlan(UUID mealId, ResourcePlanInput request) {
		throw new NotImplementedException();
	}


	@Override
	public AvailabilityView availability(UUID orderId) {
		throw new NotImplementedException();
	}


	@Override
	public OrderView accept(UUID orderId, UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	@Override
	public OrderView reject(UUID orderId, RejectOrder request) {
		throw new NotImplementedException();
	}
}
