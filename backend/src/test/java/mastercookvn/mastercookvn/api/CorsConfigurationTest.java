package mastercookvn.mastercookvn.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import mastercookvn.mastercookvn.settings.SettingsController;
import mastercookvn.mastercookvn.settings.ReviewSettingsOperations;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SettingsController.class)
@Import({ApiReviewConfiguration.class, CorsConfiguration.class, ReviewSettingsOperations.class})
@ActiveProfiles("api-review")
class CorsConfigurationTest {
	@Autowired
	private MockMvc mvc;

	@Test
	void allowedOriginReceivesCorsHeadersOnApiErrors() throws Exception {
		mvc.perform(get("/api/v1/business-settings").header(HttpHeaders.ORIGIN, "http://localhost:3000"))
				.andExpect(status().isNotImplemented())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
	}


	@ParameterizedTest
	@ValueSource(strings = {"GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"})
	void apiPreflightAllowsSupportedMethodsAndRequestHeaders(String method) throws Exception {
		mvc.perform(options("/api/v1/business-settings").header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type,Idempotency-Key"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "Content-Type, Idempotency-Key"))
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
	}


	@ParameterizedTest
	@ValueSource(strings = {"https://untrusted.example", "http://localhost:3001", "null"})
	void unlistedOriginsAreRejected(String origin) throws Exception {
		mvc.perform(options("/api/v1/business-settings").header(HttpHeaders.ORIGIN, origin)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT")).andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}


	@Test
	void unlistedOriginIsRejectedOnActualRequest() throws Exception {
		mvc.perform(get("/api/v1/business-settings").header(HttpHeaders.ORIGIN, "https://untrusted.example"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}


	@Test
	void unsupportedMethodIsRejected() throws Exception {
		mvc.perform(options("/api/v1/business-settings").header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "TRACE")).andExpect(status().isForbidden());
	}


	@Test
	void corsIsNotEnabledOutsideApi() throws Exception {
		mvc.perform(options("/v3/api-docs").header(HttpHeaders.ORIGIN, "http://localhost:3000")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}


	@Test
	void sameOriginRequestsAreUnchanged() throws Exception {
		mvc.perform(get("/api/v1/business-settings")).andExpect(status().isNotImplemented())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}
}
