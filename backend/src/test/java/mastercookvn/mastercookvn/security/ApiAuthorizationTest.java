package mastercookvn.mastercookvn.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.CorsConfiguration;
import mastercookvn.mastercookvn.booking.BookingController;
import mastercookvn.mastercookvn.booking.BookingService;
import mastercookvn.mastercookvn.catalog.CatalogController;
import mastercookvn.mastercookvn.catalog.CatalogService;
import mastercookvn.mastercookvn.settings.SettingsController;
import mastercookvn.mastercookvn.settings.SettingsService;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({SettingsController.class, BookingController.class, CatalogController.class, CsrfController.class})
@Import({ApiSecurityConfiguration.class, CorsConfiguration.class, ApiExceptionHandler.class, SettingsService.class,
		BookingService.class})
@ActiveProfiles("api")
class ApiAuthorizationTest {
	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private CatalogService catalogService;

	@Test
	void anonymousCanReadPublicCatalog() throws Exception {
		mvc.perform(get("/api/v1/dishes")).andExpect(status().isOk());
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
	void unsafeRequestRequiresCsrfEvenForManager() throws Exception {
		mvc.perform(post("/api/v1/dish-categories").with(user("manager").roles("BRANCH_MANAGER"))
				.contentType("application/json").content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}


	@Test
	void csrfDoesNotGrantRolePermission() throws Exception {
		mvc.perform(post("/api/v1/dish-categories").with(user("customer").roles("CUSTOMER")).with(csrf())
				.contentType("application/json").content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isForbidden());
	}


	@Test
	void authorizedMutationWithCsrfReachesService() throws Exception {
		mvc.perform(post("/api/v1/dish-categories").with(user("manager").roles("BRANCH_MANAGER")).with(csrf())
				.contentType("application/json").content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isCreated());
		verify(catalogService).createCategory(any());
	}


	@Test
	void csrfTokenCanBeFetchedAndUsedInSameSession() throws Exception {
		var result = mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk())
				.andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN")).andExpect(jsonPath("$.token").isNotEmpty())
				.andReturn();
		var json = new tools.jackson.databind.json.JsonMapper().readTree(result.getResponse().getContentAsString());
		mvc.perform(post("/api/v1/dish-categories")
				.session((org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false))
				.with(user("manager").roles("BRANCH_MANAGER"))
				.header(json.get("headerName").asString(), json.get("token").asString()).contentType("application/json")
				.content("{\"name\":\"Món chính\",\"active\":true,\"sortOrder\":0}"))
				.andExpect(status().isCreated());
	}


	@Test
	void credentialedPreflightDoesNotRequireAuthentication() throws Exception {
		mvc.perform(options("/api/v1/business-settings").header("Origin", "http://localhost:3000")
				.header("Access-Control-Request-Method", "PUT")
				.header("Access-Control-Request-Headers", "X-CSRF-TOKEN,Content-Type")).andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"))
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
