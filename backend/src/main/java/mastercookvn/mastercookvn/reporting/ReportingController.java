package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import mastercookvn.mastercookvn.api.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1")
@Tag(name = "10. Dashboard, reports and reviews")
public class ReportingController {
	private final ReportingService service;

	public ReportingController(ReportingService service) {
		this.service = service;
	}


	@GetMapping("/dashboard")
	@Operation(summary = "Get dashboard blocks for the current user's roles", description = "Excludes unauthorized blocks. Date ranges are inclusive in Vietnam time. Use /meals for the detailed schedule. The reference radius does not produce warnings.")
	@ApiAccess(value = {CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER}, rules = "UC-BC-01; BR07; BR11–BR13")
	public DashboardView dashboard(@RequestParam LocalDate from, @RequestParam LocalDate to) {
		return service.dashboard(from, to);
	}


	@GetMapping("/dashboard/items")
	@Operation(summary = "List items in a dashboard block", description = "Sort fields: dueAt (default: ascending), code. Unauthorized blocks return 403. Returns only IDs, labels, and summaries linking to details instead of loading full records.")
	@ApiAccess(value = {CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER}, rules = "UC-BC-01; BR07; BR11–BR13")
	public PageResponse<DashboardItem> dashboardItems(@RequestParam DashboardBlock block, @RequestParam LocalDate from,
			@RequestParam LocalDate to, @Valid @ParameterObject PageQuery page) {
		return service.dashboardItems(block, from, to, page);
	}


	@GetMapping("/reports/revenue")
	@Operation(summary = "Report revenue, payments, and refunds", description = "Dates are inclusive in Vietnam time. Revenue uses service dates; payments and refunds use transaction dates. Deposits are not revenue. eventType matches the meal's free-text value exactly. Default sort: periodStartsOn,asc.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-BC-02; BR01; BR06; BR10; BR11")
	public RevenueReportView revenue(@RequestParam LocalDate from, @RequestParam LocalDate to,
			@RequestParam(defaultValue = "MONTH") ReportGrouping groupBy,
			@RequestParam(required = false) String eventType, @Valid @ParameterObject PageQuery page) {
		return service.revenue(from, to, groupBy, eventType, page);
	}


	@GetMapping("/reports/food-cost")
	@Operation(summary = "Report monthly food cost and ingredient margin", description = "Month ranges include both endpoints. Cannot filter by event type or allocate monthly costs to individual meals because ingredients are not issued per event. This is not net profit. Metrics are null for unclosed periods. Default sort: month,asc.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-BC-02; BR06; BR11")
	public PageResponse<FoodCostRow> foodCost(
			@RequestParam @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String fromMonth,
			@RequestParam @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String toMonth,
			@Valid @ParameterObject PageQuery page) {
		return service.foodCost(fromMonth, toMonth, page);
	}


	@GetMapping("/reports/bookings")
	@Operation(summary = "Report booking, cancellation, and review statistics", description = "Selects meals by service dates within the inclusive Vietnam-time range. Orders with at least one matching meal are counted once. eventType is an exact free-text match.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-BC-02; BR01; BR11; BR14")
	public BookingStatisticsView bookingStatistics(@RequestParam LocalDate from, @RequestParam LocalDate to,
			@RequestParam(required = false) String eventType) {
		return service.bookingStatistics(from, to, eventType);
	}


	@GetMapping("/reports/equipment")
	@Operation(summary = "Report current equipment stock and period movements", description = "Stock is a current snapshot, not historical stock as of to. Movements use event dates within the inclusive from/to range in Vietnam time. Sort fields: name (default: ascending), compensation.")
	@ApiAccess(value = STOREKEEPER, rules = "UC-BC-03; BR13")
	public PageResponse<EquipmentReportRow> equipment(@RequestParam LocalDate from, @RequestParam LocalDate to,
			@RequestParam(required = false) UUID equipmentTypeId, @RequestParam(required = false) Boolean belowMinimum,
			@Valid @ParameterObject PageQuery page) {
		return service.equipment(from, to, equipmentTypeId, belowMinimum, page);
	}


	@PostMapping("/meals/{mealId}/review")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Submit a meal review directly or on behalf of a customer", description = "At most one review per COMPLETED meal. The server derives the customer from the order and enteredBy from the session. Reviews are internal, with no editing, deletion, publication, or moderation.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT}, owner = true, rules = "UC-CS-01; BR14")
	public ReviewView review(@PathVariable UUID mealId, @RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody ReviewInput request) {
		return service.review(mealId, idempotencyKey, request);
	}


	@GetMapping("/meals/{mealId}/review")
	@Operation(summary = "Get a meal review", description = "Returns 404 when no review exists.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT}, owner = true, rules = "UC-CS-01; UC-DT-06; BR14")
	public ReviewView reviewDetail(@PathVariable UUID mealId) {
		return service.reviewDetail(mealId);
	}


	@GetMapping("/reviews")
	@Operation(summary = "List internal reviews", description = "from and to filter by service date. Optional rating filter: 1 to 5. Sort fields: enteredAt (default: descending), rating. This is not a public review feed.")
	@ApiAccess(value = ACCOUNTANT, rules = "UC-BC-02; BR14")
	public PageResponse<ReviewView> reviews(@RequestParam LocalDate from, @RequestParam LocalDate to,
			@RequestParam(required = false) @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(5) Integer rating,
			@RequestParam(required = false) String eventType, @Valid @ParameterObject PageQuery page) {
		return service.reviews(from, to, rating, eventType, page);
	}
}
