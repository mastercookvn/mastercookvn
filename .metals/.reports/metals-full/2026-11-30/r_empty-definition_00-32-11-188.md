error id: file:///D:/UIT/SE100/mastercookvn/backend/src/main/java/mastercookvn/mastercookvn/booking/BookingController.java:_empty_/Valid#
file:///D:/UIT/SE100/mastercookvn/backend/src/main/java/mastercookvn/mastercookvn/booking/BookingController.java
empty definition using pc, found symbol in pc: _empty_/Valid#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 1192
uri: file:///D:/UIT/SE100/mastercookvn/backend/src/main/java/mastercookvn/mastercookvn/booking/BookingController.java
text:
```scala
package mastercookvn.mastercookvn.booking;

import java.time.LocalDate;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile("api-review")
@RequestMapping("/api/v1")
@Tag(name = "04. Booking")
public class BookingController {
	@PostMapping("/estimates")
	@Operation(summary = "Estimate a multi-meal booking", description = "Does not save an order or reserve resources. Fewer dishes than recommended produces a warning only. Delivery fees remain provisional until the survey.")
	@ApiAccess(rules = "UC-DT-01; BR03; BR04; TS01; TS08–TS10; TS26")
	public EstimateView estimate(@Val@@id @RequestBody EstimateInput request) {
		throw new NotImplementedException();
	}


	@PostMapping("/orders")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Submit a customer order", description = "The customer profile comes from the session and prices are calculated by the server. Does not accept a customer ID, prices, or roles from the customer.")
	@ApiAccess(value = CUSTOMER, owner = true, rules = "UC-DT-02; BR01–BR04")
	public OrderView createOrder(@RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody CustomerOrderInput request) {
		throw new NotImplementedException();
	}


	@PostMapping("/orders/on-behalf")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create an order on behalf of a customer", description = "Finds or creates a customer profile by phone number. A name mismatch returns 409 with the existing profile for confirmation. Does not create an account.")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-02; BR01–BR04")
	public OrderView createOnBehalf(@RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody OnBehalfOrderInput request) {
		throw new NotImplementedException();
	}


	@GetMapping("/orders")
	@Operation(summary = "Search orders", description = "Sort fields: createdAt (default: descending), code, firstMealAt. Meal date filters include both endpoints in Vietnam time. q and customerId are internal-only; customers are always scoped to their session profile.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-DT-06; BR02; BR11")
	public PageResponse<OrderSummary> orders(@RequestParam(required = false) OrderStatus status,
			@RequestParam(required = false) LocalDate mealFrom, @RequestParam(required = false) LocalDate mealTo,
			@RequestParam(required = false) String q, @RequestParam(required = false) UUID customerId,
			@Valid @ParameterObject PageQuery page) {
		throw new NotImplementedException();
	}


	@GetMapping("/orders/{orderId}")
	@Operation(summary = "Get an order and its meals", description = "Includes each meal's survey and prices. Contracts, addenda, and transactions are retrieved separately by ID to avoid unbounded history payloads.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-DT-06; BR01; BR02; BR11")
	public OrderView order(@PathVariable UUID orderId) {
		throw new NotImplementedException();
	}


	@GetMapping("/meals")
	@Operation(summary = "List scheduled meals", description = "Default sort: startsAt,asc. from and to are inclusive meal dates in Vietnam time. Fields are scoped by role; purchase prices and customer notes are not exposed to roles that do not need them.")
	@ApiAccess(value = {CONSULTANT, STOREKEEPER, HR_MANAGER, ACCOUNTANT}, rules = "UC-VH-01; UC-NS-02; UC-BC-01; BR12")
	public PageResponse<MealSummary> meals(@RequestParam LocalDate from, @RequestParam LocalDate to,
			@RequestParam(required = false) MealStatus status, @Valid @ParameterObject PageQuery page) {
		throw new NotImplementedException();
	}


	@GetMapping("/meals/{mealId}")
	@Operation(summary = "Get a meal", description = "Customer, staffing, and equipment details are scoped by role. Recipes and ingredient prices are not included.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT, STOREKEEPER,
			HR_MANAGER}, owner = true, rules = "UC-DT-06; UC-NS-02; UC-VH-01; BR01")
	public MealView meal(@PathVariable UUID mealId) {
		throw new NotImplementedException();
	}


	@PutMapping("/meals/{mealId}/survey")
	@Operation(summary = "Save a meal survey", description = "Each meal requires a separate survey, even at the same address. The reference radius is display-only and never causes a distance warning or rejection. Editable only before order acceptance.")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-03; BR01; BR07; TS15–TS17")
	public SurveyView survey(@PathVariable UUID mealId, @Valid @RequestBody SurveyInput request) {
		throw new NotImplementedException();
	}


	@PutMapping("/meals/{mealId}/resource-plan")
	@Operation(summary = "Save a meal resource plan", description = "Available before order acceptance. Staffing windows are derived from meal times and the configured arrival lead time. Does not reserve resources.")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-04; BR07; BR12; BR13; TS18; TS19")
	public MealView resourcePlan(@PathVariable UUID mealId, @Valid @RequestBody ResourcePlanInput request) {
		throw new NotImplementedException();
	}


	@PostMapping("/orders/{orderId}/availability-checks")
	@Operation(summary = "Check availability for an entire order", description = "Does not create holds. Ignores expired holds and includes overlapping meals within the same order. Results do not guarantee availability when the order is later accepted.")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-04; BR07; BR12; BR13")
	public AvailabilityView availability(@PathVariable UUID orderId) {
		throw new NotImplementedException();
	}


	@PostMapping("/orders/{orderId}/acceptance")
	@Operation(summary = "Accept an entire order", description = "Rechecks and reserves all resources atomically. Missing surveys or insufficient resources return 409. Issuing a quotation does not extend the hold deadline.")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-05; BR01; BR07; TS06")
	public OrderView accept(@PathVariable UUID orderId, @RequestHeader("Idempotency-Key") UUID idempotencyKey) {
		throw new NotImplementedException();
	}


	@PostMapping("/orders/{orderId}/rejection")
	@Operation(summary = "Reject an entire order")
	@ApiAccess(value = CONSULTANT, rules = "UC-DT-05; BR07")
	public OrderView reject(@PathVariable UUID orderId, @Valid @RequestBody RejectOrder request) {
		throw new NotImplementedException();
	}
}

```


#### Short summary: 

empty definition using pc, found symbol in pc: _empty_/Valid#