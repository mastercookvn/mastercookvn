package mastercookvn.mastercookvn.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.CorsConfiguration;
import mastercookvn.mastercookvn.booking.BookingController;
import mastercookvn.mastercookvn.booking.BookingService;
import mastercookvn.mastercookvn.catalog.CatalogController;
import mastercookvn.mastercookvn.catalog.CatalogService;
import mastercookvn.mastercookvn.settings.SettingsController;
import mastercookvn.mastercookvn.settings.SettingsService;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({SettingsController.class, BookingController.class, CatalogController.class})
@Import({ApiSecurityConfiguration.class, CorsConfiguration.class, ApiExceptionHandler.class, SettingsService.class,
		BookingService.class, CatalogService.class})
@ActiveProfiles("api")
class ApiAuthorizationTest {
	@MockitoBean
	private JwtDecoder decoder;

	@MockitoBean
	private CurrentAccountJwtConverter converter;

	@Autowired
	private MockMvc mvc;

	@Test
	void anonymousCanReadPublicCatalog() throws Exception {
		mvc.perform(get("/api/v1/dishes")).andExpect(status().isNotImplemented());
	}


	@Test
	void anonymousProtectedRequestReturnsProblemNotLoginRedirect() throws Exception {
		mvc.perform(get("/api/v1/business-settings")).andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
				.andExpect(jsonPath("$.instance").value("/api/v1/business-settings"))
				.andExpect(header().doesNotExist("Location"));
	}


	@Test
	void customerCannotAccessManagerSettings() throws Exception {
		mvc.perform(get("/api/v1/business-settings").with(user("customer").roles("CUSTOMER")))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}


	@Test
	void managerReachesServiceStub() throws Exception {
		mvc.perform(get("/api/v1/business-settings").with(user("manager").roles("BRANCH_MANAGER")))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void managerInheritsInternalRole() throws Exception {
		mvc.perform(get("/api/v1/orders").with(user("manager").roles("BRANCH_MANAGER")))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void anyAssignedRoleCanGrantAccess() throws Exception {
		mvc.perform(get("/api/v1/orders").with(user("staff").roles("STOREKEEPER", "CONSULTANT")))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void unrelatedInternalRoleCannotReadOrders() throws Exception {
		mvc.perform(get("/api/v1/orders").with(user("storekeeper").roles("STOREKEEPER")))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}


	@Test
	void authorizedBearerStyleMutationDoesNotRequireCsrf() throws Exception {
		mvc.perform(post("/api/v1/dish-categories").with(user("manager").roles("BRANCH_MANAGER"))
				.contentType("application/json").content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void csrfDoesNotGrantRolePermission() throws Exception {
		mvc.perform(post("/api/v1/dish-categories").with(user("customer").roles("CUSTOMER")).with(csrf())
				.contentType("application/json").content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isForbidden());
	}


	@Test
	void authorizedMutationWithCsrfReachesStub() throws Exception {
		mvc.perform(post("/api/v1/dish-categories").with(user("manager").roles("BRANCH_MANAGER")).with(csrf())
				.contentType("application/json").content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void bearerPreflightDoesNotRequireAuthenticationOrCookies() throws Exception {
		mvc.perform(options("/api/v1/business-settings").header("Origin", "http://localhost:3000")
				.header("Access-Control-Request-Method", "PUT")
				.header("Access-Control-Request-Headers", "Authorization,Content-Type")).andExpect(status().isOk())
				.andExpect(header().doesNotExist("Access-Control-Allow-Credentials"))
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
	}


	@Test
	void nonApiRoutesAreDeniedWithProblemDetails() throws Exception {
		mvc.perform(get("/private").with(user("manager").roles("BRANCH_MANAGER"))).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		mvc.perform(get("/private")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}


	@Test
	void basicAuthenticationAndClientRoleHeadersCannotAuthenticate() throws Exception {
		mvc.perform(get("/api/v1/business-settings").with(httpBasic("manager", "password")).header("X-Role",
				"BRANCH_MANAGER")).andExpect(status().isUnauthorized());
	}
}
