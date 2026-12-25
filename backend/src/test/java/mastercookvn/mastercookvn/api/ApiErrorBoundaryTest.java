package mastercookvn.mastercookvn.api;

import java.util.stream.Stream;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.booking.BookingController;
import mastercookvn.mastercookvn.booking.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiErrorBoundaryTest {
	private BookingService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(BookingService.class);
		mvc = MockMvcBuilders.standaloneSetup(new BookingController(service))
				.setControllerAdvice(new ApiExceptionHandler()).build();
	}


	static Stream<Arguments> failures() {
		return Stream.of(
				Arguments.of(new ApplicationException(Kind.INVALID_INPUT, "INVALID_RANGE", "Khoảng ngày không hợp lệ."),
						400, "INVALID_RANGE"),
				Arguments.of(new ApplicationException(Kind.UNAUTHENTICATED, "SESSION_REQUIRED", "Vui lòng đăng nhập."),
						401, "SESSION_REQUIRED"),
				Arguments.of(new ApplicationException(Kind.FORBIDDEN, "OWNER_REQUIRED", "Không có quyền truy cập."),
						403, "OWNER_REQUIRED"),
				Arguments.of(
						new ApplicationException(Kind.NOT_FOUND, "ORDER_NOT_FOUND", "Không tìm thấy đơn đặt tiệc."),
						404, "ORDER_NOT_FOUND"),
				Arguments.of(
						new ApplicationException(Kind.CONFLICT, "ORDER_STATE_CONFLICT", "Trạng thái đơn đã thay đổi."),
						409, "ORDER_STATE_CONFLICT"),
				Arguments.of(new BadCredentialsException("secret authentication details"), 401, "UNAUTHENTICATED"),
				Arguments.of(new AccessDeniedException("secret ownership details"), 403, "FORBIDDEN"),
				Arguments.of(new OptimisticLockingFailureException("secret SQL details"), 409, "PERSISTENCE_CONFLICT"),
				Arguments.of(new DataIntegrityViolationException("secret SQL details"), 500, "INTERNAL_ERROR"),
				Arguments.of(new IllegalStateException("secret implementation details"), 500, "INTERNAL_ERROR"),
				Arguments.of(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "secret framework details"),
						500, "INTERNAL_ERROR"),
				Arguments.of(new MaxUploadSizeExceededException(1024), 413, "HTTP_413"),
				Arguments.of(new MissingRecordFailure(), 404, "HTTP_404"),
				Arguments.of(new InheritedMissingRecordFailure(), 404, "HTTP_404"),
				Arguments.of(new UnavailableFailure(), 503, "INTERNAL_ERROR"));
	}


	@ParameterizedTest
	@MethodSource("failures")
	void errorsKeepTheirStatusWithoutLeakingDiagnostics(RuntimeException failure, int status, String code)
			throws Exception {
		when(service.order(any())).thenThrow(failure);
		var result = mvc.perform(get("/api/v1/orders/00000000-0000-0000-0000-000000000001"))
				.andExpect(status().is(status))
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.status").value(status)).andExpect(jsonPath("$.code").value(code))
				.andExpect(jsonPath("$.instance").value("/api/v1/orders/00000000-0000-0000-0000-000000000001"))
				.andExpect(content().string(not(containsString("secret"))));
		if (status >= 500) {
			result.andExpect(jsonPath("$.errorId").isNotEmpty());
		} else if (failure instanceof ApplicationException) {
			result.andExpect(jsonPath("$.detail").value(failure.getMessage()));
		}
	}


	@Test
	void malformedRequestNeverReachesService() throws Exception {
		mvc.perform(get("/api/v1/orders/not-a-uuid")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Yêu cầu không hợp lệ."))
				.andExpect(content().string(not(containsString("UUID"))));
		verifyNoInteractions(service);
	}


	@Test
	void unreadableFilterValueIsDescribedWithoutJavaTypesOrTheRejectedValue() throws Exception {
		mvc.perform(get("/api/v1/orders").param("mealFrom", "2026--01")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Dữ liệu đầu vào không hợp lệ."))
				.andExpect(jsonPath("$.errors[0].field").value("mealFrom"))
				.andExpect(jsonPath("$.errors[0].message").value("sai định dạng"))
				.andExpect(content().string(not(containsString("java"))))
				.andExpect(content().string(not(containsString("springframework"))))
				.andExpect(content().string(not(containsString("2026--01"))));
		verifyNoInteractions(service);
	}


	@Test
	void malformedBodyDoesNotExposeParserDetails() throws Exception {
		mvc.perform(post("/api/v1/orders").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001")
				.contentType("application/json").content("{\"customer\": [")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Yêu cầu không hợp lệ."));
		verifyNoInteractions(service);
	}


	@Test
	void methodAndMediaTypeFailuresAreNotConvertedIntoServerFailures() throws Exception {
		mvc.perform(delete("/api/v1/orders")).andExpect(status().isMethodNotAllowed())
				.andExpect(header().exists("Allow"));
		mvc.perform(post("/api/v1/orders").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001")
				.contentType("text/plain").content("invalid")).andExpect(status().isUnsupportedMediaType());
		verifyNoInteractions(service);
	}


	@ResponseStatus(value = HttpStatus.NOT_FOUND, reason = "secret record details")
	private static class MissingRecordFailure extends RuntimeException {
		MissingRecordFailure() {
			super("secret exception details");
		}
	}

	private static class InheritedMissingRecordFailure extends MissingRecordFailure {
	}

	@ResponseStatus(code = HttpStatus.SERVICE_UNAVAILABLE, reason = "secret infrastructure details")
	private static class UnavailableFailure extends RuntimeException {
	}
}
