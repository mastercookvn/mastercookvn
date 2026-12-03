package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

@Service
public class BookingService {
	public EstimateView estimate(EstimateInput request) {
		throw new NotImplementedException();
	}


	public OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request) {
		throw new NotImplementedException();
	}


	public OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<OrderSummary> orders(OrderStatus status, LocalDate mealFrom, LocalDate mealTo, String q,
			UUID customerId, PageQuery page) {
		throw new NotImplementedException();
	}


	public OrderView order(UUID orderId) {
		throw new NotImplementedException();
	}


	public PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page) {
		throw new NotImplementedException();
	}


	public MealView meal(UUID mealId) {
		throw new NotImplementedException();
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
