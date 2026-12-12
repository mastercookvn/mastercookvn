package mastercookvn.mastercookvn.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import mastercookvn.mastercookvn.accounts.AuthRateLimitService;
import mastercookvn.mastercookvn.accounts.AuthenticationRateLimitedException;
import mastercookvn.mastercookvn.api.AuthenticationRateLimitFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

class AuthenticationRateLimitFlowTest {
	private final AuthRateLimitService limits = mock(AuthRateLimitService.class);

	private final AuthenticationRateLimitFilter filter = new AuthenticationRateLimitFilter(limits,
			JsonMapper.builder().build());

	@Test
	void bodyCanBeReadAgainAndOnlyThePeerAddressAndCanonicalPhoneAreUsed() throws Exception {
		var request = request("POST", "/api/v1/auth/session",
				"{\"phone\":\"+84 (901) 234-567\",\"password\":\"secret\"}");
		request.addHeader("X-Forwarded-For", "203.0.113.99");
		var body = new AtomicReference<String>();
		filter.doFilter(request, new MockHttpServletResponse(), (incoming, response) -> body
				.set(new String(incoming.getInputStream().readAllBytes(), StandardCharsets.UTF_8)));
		assertThat(body.get()).contains("\"password\":\"secret\"");
		var order = inOrder(limits);
		order.verify(limits).consume(AuthRateLimitService.Operation.LOGIN, "192.0.2.1", null);
		order.verify(limits).consumeLoginPhone("0901234567");
		verifyNoMoreInteractions(limits);
	}


	@Test
	void quotaStopsDownstreamWorkWithSafe429AndRetryHeader() throws Exception {
		doThrow(new AuthenticationRateLimitedException(17)).when(limits).consume(any(), anyString(), isNull());
		var response = new MockHttpServletResponse();
		filter.doFilter(request("POST", "/api/v1/auth/session", "{\"phone\":\"0901234567\",\"password\":\"secret\"}"),
				response, (request, result) -> {
					throw new AssertionError("Authentication must not run");
				});
		assertThat(response.getStatus()).isEqualTo(429);
		assertThat(response.getHeader("Retry-After")).isEqualTo("17");
		assertThat(response.getHeader("Cache-Control")).contains("no-store");
		assertThat(response.getContentAsString()).contains("AUTH_RATE_LIMITED").doesNotContain("secret", "0901234567");
		verify(limits, never()).consumeLoginPhone(anyString());
	}


	@Test
	void oversizedAndMalformedBodiesConsumeIpQuotaWithoutPhoneOrAuthenticationWork() throws Exception {
		var oversized = new MockHttpServletResponse();
		filter.doFilter(request("POST", "/api/v1/auth/registrations", "a".repeat(16385)), oversized,
				(request, response) -> {
					throw new AssertionError("Oversized body must not reach authentication");
				});
		assertThat(oversized.getStatus()).isEqualTo(413);
		var malformed = request("POST", "/api/v1/auth/session", "{bad");
		var received = new AtomicReference<String>();
		filter.doFilter(malformed, new MockHttpServletResponse(), (request, response) -> received
				.set(new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8)));
		assertThat(received.get()).isEqualTo("{bad");
		verify(limits).consume(AuthRateLimitService.Operation.REGISTER, "192.0.2.1", null);
		verify(limits).consume(AuthRateLimitService.Operation.LOGIN, "192.0.2.1", null);
		verify(limits, never()).consumeLoginPhone(anyString());
	}


	@Test
	void infrastructureErrorsFailClosedAndUnrelatedRoutesDoNotConsumeQuota() throws Exception {
		doThrow(new IllegalStateException("secret database details")).when(limits).consume(any(), anyString(),
				isNull());
		var response = new MockHttpServletResponse();
		filter.doFilter(request("POST", "/api/v1/auth/refresh", "{}"), response, (request, result) -> {
			throw new AssertionError("Database outage must not bypass limiter");
		});
		assertThat(response.getStatus()).isEqualTo(500);
		assertThat(response.getContentAsString()).contains("INTERNAL_ERROR", "errorId")
				.doesNotContain("secret database details");
		clearInvocations(limits);
		filter.doFilter(request("GET", "/api/v1/auth/session", ""), new MockHttpServletResponse(),
				(request, result) -> {
				});
		filter.doFilter(request("OPTIONS", "/api/v1/auth/session", ""), new MockHttpServletResponse(),
				(request, result) -> {
				});
		verifyNoInteractions(limits);
	}


	private MockHttpServletRequest request(String method, String path, String body) {
		var request = new MockHttpServletRequest(method, path);
		request.setRemoteAddr("192.0.2.1");
		request.setContentType("application/json");
		request.setContent(body.getBytes(StandardCharsets.UTF_8));
		return request;
	}
}
