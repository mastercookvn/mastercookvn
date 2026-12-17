package mastercookvn.mastercookvn.security;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.json.JsonMapper;

public final class SecurityProblemHandler implements AuthenticationEntryPoint, AccessDeniedHandler {
	private static final Logger log = LoggerFactory.getLogger(SecurityProblemHandler.class);

	private final JsonMapper mapper;

	public SecurityProblemHandler(JsonMapper mapper) {
		this.mapper = mapper;
	}


	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
			throws IOException {
		if (exception instanceof AccountAuthenticationUnavailableException) {
			String errorId = UUID.randomUUID().toString();
			log.error("Authentication infrastructure failure [{}]", errorId, exception);
			ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
					"Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
			problem.setInstance(URI.create(request.getRequestURI()));
			problem.setProperty("code", "INTERNAL_ERROR");
			problem.setProperty("errorId", errorId);
			response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
			response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
			mapper.writeValue(response.getOutputStream(), problem);
			return;
		}
		response.setHeader("WWW-Authenticate", "Bearer");
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập.");
		problem.setProperty("code", "UNAUTHENTICATED");
		write(request, response, problem);
	}


	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
			throws IOException {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
				"Bạn không có quyền thực hiện thao tác này.");
		problem.setProperty("code", "FORBIDDEN");
		write(request, response, problem);
	}


	private void write(HttpServletRequest request, HttpServletResponse response, ProblemDetail problem)
			throws IOException {
		problem.setInstance(URI.create(request.getRequestURI()));
		response.setStatus(problem.getStatus());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		mapper.writeValue(response.getOutputStream(), problem);
	}
}
