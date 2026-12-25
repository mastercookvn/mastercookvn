package mastercookvn.mastercookvn.api;

import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Violation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

final class FrameworkExceptionResponses extends ResponseEntityExceptionHandler {
	private static final Logger log = LoggerFactory.getLogger(FrameworkExceptionResponses.class);

	private static final String INVALID_FORMAT = "sai định dạng";

	private static final String FAILURE_ATTRIBUTE = FrameworkExceptionResponses.class.getName() + ".failure";

	ResponseEntity<Object> respond(Exception exception, WebRequest request) throws Exception {
		request.setAttribute(FAILURE_ATTRIBUTE, exception, WebRequest.SCOPE_REQUEST);
		try {
			return handleException(exception, request);
		} finally {
			request.removeAttribute(FAILURE_ATTRIBUTE, WebRequest.SCOPE_REQUEST);
		}
	}


	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Dữ liệu đầu vào không hợp lệ.");
		List<Violation> errors = exception.getBindingResult().getFieldErrors().stream()
				.map(FrameworkExceptionResponses::violation).toList();
		problem.setProperty("errors", errors);
		return handleExceptionInternal(exception, problem, headers, status, request);
	}


	private static Violation violation(FieldError error) {
		// Spring's default text for these names Java types or the raw regex.
		boolean technical = error.isBindingFailure() || "Pattern".equals(error.getCode());
		return new Violation(error.getField(), technical ? INVALID_FORMAT : error.getDefaultMessage());
	}


	private static String publicDetail(HttpStatusCode status) {
		return switch (status.value()) {
			case 400 -> "Yêu cầu không hợp lệ.";
			case 404 -> "Không tìm thấy nội dung yêu cầu.";
			case 405 -> "Thao tác này không được hỗ trợ.";
			case 413 -> "Tệp tải lên quá lớn.";
			case 415 -> "Định dạng tệp không được hỗ trợ.";
			default -> "Không thể thực hiện yêu cầu.";
		};
	}


	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
			WebRequest request) {
		if (status.is5xxServerError()) {
			String errorId = UUID.randomUUID().toString();
			Throwable failure = (Throwable) request.getAttribute(FAILURE_ATTRIBUTE, WebRequest.SCOPE_REQUEST);
			log.error("Framework API failure [errorId={}]", errorId, failure);
			ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
					"Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
			problem.setProperty("code", "INTERNAL_ERROR");
			problem.setProperty("errorId", errorId);
			body = problem;
		} else if (body instanceof ProblemDetail problem) {
			if (problem.getProperties() == null || !problem.getProperties().containsKey("errors")) {
				problem.setDetail(publicDetail(status));
			}
			problem.setProperty("code", "HTTP_" + status.value());
		}
		return super.createResponseEntity(body, headers, status, request);
	}
}
