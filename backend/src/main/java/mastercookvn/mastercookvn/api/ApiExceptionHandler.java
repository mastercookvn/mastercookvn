package mastercookvn.mastercookvn.api;

import java.util.UUID;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceAware;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

@RestControllerAdvice
@Profile({"api-review", "api"})
public class ApiExceptionHandler implements MessageSourceAware {
	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	private final FrameworkExceptionResponses framework = new FrameworkExceptionResponses();

	@Override
	public void setMessageSource(MessageSource messageSource) {
		framework.setMessageSource(messageSource);
	}


	@ExceptionHandler(NotImplementedException.class)
	ProblemDetail notImplemented(NotImplementedException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_IMPLEMENTED, exception.getMessage());
		problem.setProperty("code", "NOT_IMPLEMENTED");
		return problem;
	}


	@ExceptionHandler(ApplicationException.class)
	ProblemDetail application(ApplicationException exception) {
		HttpStatus status = switch (exception.kind()) {
			case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
			case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
			case FORBIDDEN -> HttpStatus.FORBIDDEN;
			case NOT_FOUND -> HttpStatus.NOT_FOUND;
			case CONFLICT -> HttpStatus.CONFLICT;
		};
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
		problem.setProperty("code", exception.code());
		return problem;
	}


	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail unauthenticated(AuthenticationException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập.");
		problem.setProperty("code", "UNAUTHENTICATED");
		return problem;
	}


	@ExceptionHandler(AccessDeniedException.class)
	ProblemDetail forbidden(AccessDeniedException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
				"Bạn không có quyền thực hiện thao tác này.");
		problem.setProperty("code", "FORBIDDEN");
		return problem;
	}


	@ExceptionHandler(OptimisticLockingFailureException.class)
	ProblemDetail persistenceConflict(OptimisticLockingFailureException exception) {
		log.warn("Persistence conflict", exception);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Dữ liệu đã thay đổi hoặc xung đột. Vui lòng tải lại và kiểm tra trước khi thử lại.");
		problem.setProperty("code", "PERSISTENCE_CONFLICT");
		return problem;
	}


	@ExceptionHandler(Exception.class)
	Object fallback(Exception exception, WebRequest request) {
		try {
			return framework.respond(exception, request);
		} catch (Exception unhandled) {
			return unexpected(unhandled);
		}
	}


	private ProblemDetail unexpected(Exception exception) {
		ResponseStatus annotation = AnnotatedElementUtils.findMergedAnnotation(exception.getClass(),
				ResponseStatus.class);
		HttpStatus status = annotation == null ? HttpStatus.INTERNAL_SERVER_ERROR : annotation.code();
		if (!status.is5xxServerError()) {
			ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Không thể thực hiện yêu cầu.");
			problem.setProperty("code", "HTTP_" + status.value());
			return problem;
		}
		String errorId = UUID.randomUUID().toString();
		log.error("Unhandled API failure [errorId={}]", errorId, exception);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
				"Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
		problem.setProperty("code", "INTERNAL_ERROR");
		problem.setProperty("errorId", errorId);
		return problem;
	}


}
