package mastercookvn.mastercookvn.api;

import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import mastercookvn.mastercookvn.accounts.AccountIdentityPolicy;
import mastercookvn.mastercookvn.accounts.AuthRateLimitService;
import mastercookvn.mastercookvn.accounts.AuthRateLimitService.Operation;
import mastercookvn.mastercookvn.accounts.AuthenticationRateLimitedException;
import mastercookvn.mastercookvn.accounts.InvalidPhoneException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

public final class AuthenticationRateLimitFilter extends OncePerRequestFilter {
	private static final Logger log = LoggerFactory.getLogger(AuthenticationRateLimitFilter.class);

	private static final int MAXIMUM_BODY_BYTES = 16 * 1024;

	private static final PathPattern SESSION = PathPatternParser.defaultInstance.parse("/api/v1/auth/session");

	private static final PathPattern REGISTRATIONS = PathPatternParser.defaultInstance
			.parse("/api/v1/auth/registrations");

	private static final PathPattern REFRESH = PathPatternParser.defaultInstance.parse("/api/v1/auth/refresh");

	private static final PathPattern DEMO_SESSION = PathPatternParser.defaultInstance
			.parse("/api/v1/demo/session/{role}");

	private final AuthRateLimitService limits;

	private final JsonMapper json;

	public AuthenticationRateLimitFilter(AuthRateLimitService limits, JsonMapper json) {
		this.limits = limits;
		this.json = json;
	}


	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Operation operation = credentialOperation(request);
		if (operation == null) {
			chain.doFilter(request, response);
			return;
		}
		byte[] body;
		try {
			limits.consume(operation, request.getRemoteAddr(), null);
			body = credentialBody(request, response);
			if (body == null) {
				return;
			}
			if (operation == Operation.LOGIN) {
				consumeLoginPhone(body);
			}
		} catch (AuthenticationRateLimitedException failure) {
			response.setHeader("Retry-After", Long.toString(failure.retryAfterSeconds()));
			write(response, ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, failure.getMessage()),
					request, "AUTH_RATE_LIMITED");
			return;
		} catch (RuntimeException | IOException failure) {
			String errorId = UUID.randomUUID().toString();
			log.error("Authentication rate limiting failed; errorId={}", errorId, failure);
			ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
					"Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
			problem.setProperty("errorId", errorId);
			write(response, problem, request, "INTERNAL_ERROR");
			return;
		}
		chain.doFilter(new BufferedAuthenticationRequest(request, body), response);
	}


	private byte[] credentialBody(HttpServletRequest request, HttpServletResponse response) throws IOException {
		byte[] body = request.getInputStream().readNBytes(MAXIMUM_BODY_BYTES + 1);
		if (body.length > MAXIMUM_BODY_BYTES) {
			write(response, ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE,
					"Nội dung yêu cầu vượt quá giới hạn cho phép."), request, "REQUEST_TOO_LARGE");
			return null;
		}
		var encoding = request.getContentType() == null
				? null
				: MediaType.parseMediaType(request.getContentType()).getCharset();
		if (encoding != null && !StandardCharsets.UTF_8.equals(encoding)) {
			write(response, ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
					"Yêu cầu xác thực phải sử dụng mã hóa UTF-8."), request, "UNSUPPORTED_AUTH_ENCODING");
			return null;
		}
		return body;
	}


	private void consumeLoginPhone(byte[] body) {
		String phone = null;
		try {
			var node = json.readTree(body);
			if (node != null && node.path("phone").isTextual()) {
				phone = AccountIdentityPolicy.normalizePhone(node.path("phone").asString());
			}
		} catch (JacksonException | InvalidPhoneException invalidInput) {
			phone = null;
		}
		if (phone != null) {
			limits.consumeLoginPhone(phone);
		}
	}


	private Operation credentialOperation(HttpServletRequest request) {
		PathContainer path = PathContainer
				.parsePath(request.getRequestURI().substring(request.getContextPath().length()));
		if ("DELETE".equals(request.getMethod()) && SESSION.matches(path)) {
			return Operation.LOGOUT;
		}
		if (!"POST".equals(request.getMethod())) {
			return null;
		}
		if (SESSION.matches(path) || DEMO_SESSION.matches(path)) {
			return Operation.LOGIN;
		}
		if (REGISTRATIONS.matches(path)) {
			return Operation.REGISTER;
		}
		return REFRESH.matches(path) ? Operation.REFRESH : null;
	}


	private void write(HttpServletResponse response, ProblemDetail problem, HttpServletRequest request, String code)
			throws IOException {
		problem.setInstance(URI.create(request.getRequestURI()));
		problem.setProperty("code", code);
		response.setStatus(problem.getStatus());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setHeader("Cache-Control", "no-store");
		json.writeValue(response.getOutputStream(), problem);
	}

	private static final class BufferedAuthenticationRequest extends HttpServletRequestWrapper {
		private final byte[] body;

		private BufferedAuthenticationRequest(HttpServletRequest request, byte[] body) {
			super(request);
			this.body = body;
		}


		@Override
		public ServletInputStream getInputStream() {
			ByteArrayInputStream input = new ByteArrayInputStream(body);
			return new ServletInputStream() {
				@Override
				public int read() {
					return input.read();
				}


				@Override
				public boolean isFinished() {
					return input.available() == 0;
				}


				@Override
				public boolean isReady() {
					return true;
				}


				@Override
				public void setReadListener(ReadListener listener) {
					throw new UnsupportedOperationException("Authentication request bodies are read synchronously.");
				}
			};
		}


		@Override
		public BufferedReader getReader() {
			return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
		}
	}
}
