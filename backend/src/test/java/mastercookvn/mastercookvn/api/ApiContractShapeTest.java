package mastercookvn.mastercookvn.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import mastercookvn.mastercookvn.booking.BookingController;
import mastercookvn.mastercookvn.booking.ReviewBookingOperations;
import mastercookvn.mastercookvn.payments.PaymentController;
import mastercookvn.mastercookvn.payments.ReviewPaymentOperations;
import mastercookvn.mastercookvn.reporting.ReportingController;
import mastercookvn.mastercookvn.reporting.ReviewReportingOperations;
import mastercookvn.mastercookvn.accounts.AccountController;
import mastercookvn.mastercookvn.accounts.ReviewAccountOperations;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiContractShapeTest {
	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders
				.standaloneSetup(new BookingController(new ReviewBookingOperations()),
						new PaymentController(new ReviewPaymentOperations()),
						new ReportingController(new ReviewReportingOperations()),
						new AccountController(new ReviewAccountOperations()))
				.setControllerAdvice(new ApiExceptionHandler()).build();
	}


	@Test
	void validRequestIsExplicitlyNotImplemented() throws Exception {
		mvc.perform(get("/api/v1/orders")).andExpect(status().isNotImplemented())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(501)).andExpect(jsonPath("$.instance").value("/api/v1/orders"));
	}


	@Test
	void emptyBookingIsRejectedBeforeStub() throws Exception {
		mvc.perform(post("/api/v1/orders").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001")
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"meals":[]}
						""")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("meals"));
	}


	@Test
	void idempotencyKeyIsRequired() throws Exception {
		mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}


	@Test
	void negativeNestedPaymentAllocationIsRejected() throws Exception {
		mvc.perform(post("/api/v1/contracts/00000000-0000-0000-0000-000000000001/manual-payments")
				.header("Idempotency-Key", "00000000-0000-0000-0000-000000000002")
				.contentType(MediaType.APPLICATION_JSON).content("""
						{
						  "amount": 100000, "method": "CASH", "occurredAt": "2026-11-29T11:00:00+07:00",
						  "referenceCode": "RECEIPT-001",
						  "allocations": [{"mealId": "00000000-0000-0000-0000-000000000003", "amount": -1}]
						}
						""")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("allocations[0].amount"));
	}


	@Test
	void reviewRatingOutsideDomainRangeIsRejected() throws Exception {
		mvc.perform(post("/api/v1/meals/00000000-0000-0000-0000-000000000001/review")
				.header("Idempotency-Key", "00000000-0000-0000-0000-000000000002")
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"rating":6,"comment":"Không hợp lệ"}
						""")).andExpect(status().isBadRequest());
	}


	@Test
	void oversizedPageIsRejected() throws Exception {
		mvc.perform(get("/api/v1/orders").param("size", "101")).andExpect(status().isBadRequest());
	}


	@Test
	void malformedIdentifierIsRejected() throws Exception {
		mvc.perform(get("/api/v1/orders/not-a-uuid")).andExpect(status().isBadRequest());
	}


	@Test
	void roleFilterBindsToTheApiEnumRatherThanThePersistenceEntity() throws Exception {
		mvc.perform(get("/api/v1/accounts").param("role", "CONSULTANT")).andExpect(status().isNotImplemented());
		mvc.perform(get("/api/v1/accounts").param("role", "UNKNOWN")).andExpect(status().isBadRequest());
	}
}
