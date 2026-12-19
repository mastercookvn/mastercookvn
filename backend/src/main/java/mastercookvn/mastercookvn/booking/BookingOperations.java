package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.time.LocalDate;
import java.util.UUID;

public interface BookingOperations {
	EstimateView estimate(EstimateInput request);


	OrderView createOrder(UUID idempotencyKey, CustomerOrderInput request);


	OrderView createOnBehalf(UUID idempotencyKey, OnBehalfOrderInput request);


	PageResponse<OrderSummary> orders(OrderFilter filter, PageQuery page);


	OrderView order(UUID orderId);


	PageResponse<MealSummary> meals(LocalDate from, LocalDate to, MealStatus status, PageQuery page);


	MealView meal(UUID mealId);


	SurveyView survey(UUID mealId, SurveyInput request);


	MealView resourcePlan(UUID mealId, ResourcePlanInput request);


	AvailabilityView availability(UUID orderId);


	OrderView accept(UUID orderId, UUID idempotencyKey,
			mastercookvn.mastercookvn.contracts.ContractDtos.IssueContractInput request);


	OrderView reject(UUID orderId, RejectOrder request);
}
