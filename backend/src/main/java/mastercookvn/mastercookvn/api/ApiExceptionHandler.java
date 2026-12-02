package mastercookvn.mastercookvn.api;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import mastercookvn.mastercookvn.api.ApiTypes.Violation;

@RestControllerAdvice
@Profile("api-review")
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
	@ExceptionHandler(NotImplementedException.class)
	ProblemDetail notImplemented(NotImplementedException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_IMPLEMENTED, exception.getMessage());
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
}
