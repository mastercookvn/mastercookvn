package mastercookvn.mastercookvn.api;

import java.util.List;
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
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import mastercookvn.mastercookvn.api.ApiTypes.Violation;

@RestControllerAdvice
@Profile("api-review")
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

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
    ProblemDetail fallback(Exception exception) {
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
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            String errorId = UUID.randomUUID().toString();
            log.error("Framework API failure [errorId={}]", errorId, exception);
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
                    "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
            problem.setProperty("code", "INTERNAL_ERROR");
            problem.setProperty("errorId", errorId);
            body = problem;
        }
        return super.handleExceptionInternal(exception, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        if (!status.is5xxServerError() && body instanceof ProblemDetail problem) {
            problem.setProperty("code", "HTTP_" + status.value());
        }
        return super.createResponseEntity(body, headers, status, request);
    }
}
