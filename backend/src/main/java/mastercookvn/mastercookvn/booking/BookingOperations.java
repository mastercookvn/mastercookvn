package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

/** Booking use cases behind {@link BookingController}. */
public interface BookingOperations {
	EstimateView estimate(EstimateInput request);


	OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request);


	OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request);


	PageResponse<OrderSummary> orders(OrderStatus status, LocalDate mealFrom, LocalDate mealTo, String q, UUID customerId, PageQuery page);


	OrderView order(UUID orderId);


	PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page);


	MealView meal(UUID mealId);


	SurveyView survey(UUID mealId, SurveyInput request);


	MealView resourcePlan(UUID mealId, ResourcePlanInput request);


	AvailabilityView availability(UUID orderId);


	OrderView accept(UUID orderId, UUID idempotencyKey);


	OrderView reject(UUID orderId, RejectOrder request);
}
