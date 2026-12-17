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

@WebMvcTest(value = SettingsController.class, properties = "app.cors.allowed-origins=https://app.example.com,https://admin.example.com")
@Import({ApiReviewConfiguration.class, CorsConfiguration.class, ReviewSettingsOperations.class})
@ActiveProfiles("api-review")
class CorsAllowedOriginsTest {
	@Autowired
	private MockMvc mvc;

	@ParameterizedTest
	@ValueSource(strings = {"https://app.example.com", "https://admin.example.com"})
	void configuredOriginsAreAllowed(String origin) throws Exception {
		mvc.perform(get("/api/v1/business-settings").header(HttpHeaders.ORIGIN, origin))
				.andExpect(status().isNotImplemented())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin));
	}


	@Test
	void overrideReplacesDefaultLocalOrigin() throws Exception {
		mvc.perform(get("/api/v1/business-settings").header(HttpHeaders.ORIGIN, "http://localhost:3000"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}
}
