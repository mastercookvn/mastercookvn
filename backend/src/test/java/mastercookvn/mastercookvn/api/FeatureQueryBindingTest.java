package mastercookvn.mastercookvn.api;

import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.ReportGrouping.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.BookingDtos.OrderFilter;
import mastercookvn.mastercookvn.payments.PaymentDtos.PaymentFilter;
import mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import mastercookvn.mastercookvn.booking.BookingController;
import mastercookvn.mastercookvn.booking.BookingService;
import mastercookvn.mastercookvn.payments.PaymentController;
import mastercookvn.mastercookvn.payments.PaymentService;
import mastercookvn.mastercookvn.reporting.ReportingController;
import mastercookvn.mastercookvn.reporting.ReportingService;
import mastercookvn.mastercookvn.staffing.StaffingController;
import mastercookvn.mastercookvn.staffing.StaffingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FeatureQueryBindingTest {
	private final BookingService booking = mock(BookingService.class);

	private final PaymentService payments = mock(PaymentService.class);

	private final StaffingService staffing = mock(StaffingService.class);

	private final ReportingService reporting = mock(ReportingService.class);

	private final UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private final LocalDate from = LocalDate.of(2026, 12, 1);

	private final LocalDate to = LocalDate.of(2026, 12, 31);

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders
				.standaloneSetup(new BookingController(booking), new PaymentController(payments),
						new StaffingController(staffing), new ReportingController(reporting))
				.setControllerAdvice(new ApiExceptionHandler()).build();
	}


	@Test
	void queryBindingPreservesEveryExistingFilter() throws Exception {
		mvc.perform(get("/api/v1/orders").param("status", "PENDING").param("mealFrom", from.toString())
				.param("mealTo", to.toString()).param("q", "Tiệc %").param("customerId", id.toString()))
				.andExpect(status().isOk());
		verify(booking).orders(eq(new OrderFilter(OrderStatus.PENDING, from, to, "Tiệc %", id)), any(PageQuery.class));

		mvc.perform(get("/api/v1/contracts/{id}/transactions", id).param("type", "REFUND").param("status", "SUCCEEDED")
				.param("from", from.toString()).param("to", to.toString())
				.param("contractId", UUID.randomUUID().toString())).andExpect(status().isOk());
		verify(payments).transactions(
				eq(new PaymentFilter(id, TransactionKind.REFUND, PaymentStatus.SUCCEEDED, from, to)),
				any(PageQuery.class));

		mvc.perform(get("/api/v1/staff").param("q", "An").param("position", "COOK").param("type", "TEMPORARY")
				.param("active", "false")).andExpect(status().isOk());
		verify(staffing).staff(eq(new StaffFilter("An", StaffPosition.COOK, StaffType.TEMPORARY, false)),
				any(PageQuery.class));

		mvc.perform(get("/api/v1/staff-assignments").param("from", from.toString()).param("to", to.toString())
				.param("staffId", id.toString()).param("mealId", id.toString()).param("cancelled", "true"))
				.andExpect(status().isOk());
		verify(staffing).assignments(eq(new AssignmentFilter(from, to, id, id, true)), any(PageQuery.class));

		mvc.perform(get("/api/v1/reports/revenue").param("from", from.toString()).param("to", to.toString())
				.param("groupBy", "DAY").param("eventType", "Tiệc gia đình")).andExpect(status().isOk());
		verify(reporting).revenue(eq(new RevenueFilter(from, to, DAY, "Tiệc gia đình")), any(PageQuery.class));

		mvc.perform(get("/api/v1/reports/equipment").param("from", from.toString()).param("to", to.toString())
				.param("equipmentTypeId", id.toString()).param("belowMinimum", "false")).andExpect(status().isOk());
		verify(reporting).equipment(eq(new EquipmentReportFilter(from, to, id, false)), any(PageQuery.class));

		mvc.perform(get("/api/v1/reviews").param("from", from.toString()).param("to", to.toString())
				.param("rating", "5").param("eventType", "Hội nghị")).andExpect(status().isOk());
		verify(reporting).reviews(eq(new ReviewFilter(from, to, 5, "Hội nghị")), any(PageQuery.class));
	}


	@Test
	void optionalValuesAndMonthlyGroupingKeepTheirDefaults() throws Exception {
		mvc.perform(get("/api/v1/orders")).andExpect(status().isOk());
		verify(booking).orders(eq(new OrderFilter(null, null, null, null, null)), any(PageQuery.class));
		mvc.perform(get("/api/v1/staff")).andExpect(status().isOk());
		verify(staffing).staff(eq(new StaffFilter(null, null, null, null)), any(PageQuery.class));
		mvc.perform(get("/api/v1/contracts/{id}/transactions", id)).andExpect(status().isOk());
		verify(payments).transactions(eq(new PaymentFilter(id, null, null, null, null)), any(PageQuery.class));
		mvc.perform(get("/api/v1/reports/revenue").param("from", from.toString()).param("to", to.toString()))
				.andExpect(status().isOk());
		verify(reporting).revenue(eq(new RevenueFilter(from, to, MONTH, null)), any(PageQuery.class));
	}


	@Test
	void malformedAndMissingRequiredFiltersAreRejectedBeforeTheService() throws Exception {
		mvc.perform(get("/api/v1/orders").param("status", "UNKNOWN")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/orders").param("customerId", "invalid")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/staff").param("active", "invalid")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/staff-assignments")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/reports/revenue")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/reports/equipment").param("from", "invalid").param("to", to.toString()))
				.andExpect(status().isBadRequest());
		mvc.perform(
				get("/api/v1/reviews").param("from", from.toString()).param("to", to.toString()).param("rating", "6"))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(booking, payments, staffing, reporting);
	}
}
