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
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

final class FrameworkExceptionResponses extends ResponseEntityExceptionHandler {
	private static final Logger log = LoggerFactory.getLogger(FrameworkExceptionResponses.class);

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
				.map(error -> new Violation(error.getField(), error.getDefaultMessage())).toList();
		problem.setProperty("errors", errors);
		return handleExceptionInternal(exception, problem, headers, status, request);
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
			problem.setProperty("code", "HTTP_" + status.value());
		}
		return super.createResponseEntity(body, headers, status, request);
	}
}
