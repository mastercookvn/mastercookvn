package mastercookvn.mastercookvn.security;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos;
import mastercookvn.mastercookvn.accounts.AccountLoginService;
import mastercookvn.mastercookvn.accounts.InvalidCredentialsException;
import mastercookvn.mastercookvn.accounts.LoginController;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.api.CorsConfiguration;
import mastercookvn.mastercookvn.settings.SettingsController;
import mastercookvn.mastercookvn.settings.SettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({LoginController.class, CsrfController.class, SettingsController.class})
@Import({ApiSecurityConfiguration.class, LoginConfiguration.class, LoginSession.class, CorsConfiguration.class,
		ApiExceptionHandler.class, SettingsService.class})
@ActiveProfiles("api")
class LoginFlowTest {
	private static final String CREDENTIALS = """
			{"phone":"0901234567","password":"correct"}
			""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JsonMapper mapper;

	@MockitoBean
	private AccountLoginService login;

	private MockHttpSession session;

	private String csrfHeader;

	private String csrfToken;

	@BeforeEach
	void setUp() throws Exception {
		var result = mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
		session = (MockHttpSession) result.getRequest().getSession(false);
		var token = mapper.readTree(result.getResponse().getContentAsString());
		csrfHeader = token.get("headerName").asString();
		csrfToken = token.get("token").asString();
	}


	@Test
	void loginRotatesSessionPersistsIdentityAndInvalidatesOldCsrfToken() throws Exception {
		UUID id = UUID.randomUUID();
		when(login.authenticate(any())).thenReturn(new AccountDtos.AccountView(id, "Quản lý", "0901234567",
				Set.of(Role.BRANCH_MANAGER), false, null, null));
		String previousSessionId = session.getId();
		mvc.perform(post("/api/v1/auth/session").session(session).with(request -> {
			request.setRequestedSessionId(previousSessionId);
			request.setRequestedSessionIdValid(true);
			return request;
		}).header(csrfHeader, csrfToken).contentType("application/json").content(CREDENTIALS))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.roles[0]").value("BRANCH_MANAGER"))
				.andExpect(jsonPath("$.password").doesNotExist()).andExpect(jsonPath("$.passwordHash").doesNotExist());
		assertThat(session.getId()).isNotEqualTo(previousSessionId);
		SecurityContext context = (SecurityContext) session
				.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
		assertThat(context.getAuthentication().getPrincipal()).isEqualTo(new AccountPrincipal(id));
		assertThat(context.getAuthentication().getCredentials()).isNull();
		mvc.perform(get("/api/v1/business-settings").session(session)).andExpect(status().isNotImplemented());
		mvc.perform(put("/api/v1/business-settings").session(session).header(csrfHeader, csrfToken)
				.contentType("application/json").content("{}")).andExpect(status().isForbidden());
		var refreshed = mvc.perform(get("/api/v1/auth/csrf").session(session)).andExpect(status().isOk()).andReturn();
		assertThat(mapper.readTree(refreshed.getResponse().getContentAsString()).get("token").asString())
				.isNotEqualTo(csrfToken);
		verify(login).authenticate(new AccountDtos.SignIn("0901234567", "correct"));
	}


	@Test
	void assignedCustomerRoleCannotAccessManagerEndpoint() throws Exception {
		when(login.authenticate(any())).thenReturn(new AccountDtos.AccountView(UUID.randomUUID(), "Khách", "0901234567",
				Set.of(Role.CUSTOMER), false, UUID.randomUUID(), null));
		mvc.perform(post("/api/v1/auth/session").session(session).header(csrfHeader, csrfToken)
				.contentType("application/json").content(CREDENTIALS)).andExpect(status().isOk());
		mvc.perform(get("/api/v1/business-settings").session(session)).andExpect(status().isForbidden());
	}


	@Test
	void failedLoginDoesNotCreateAuthenticatedSession() throws Exception {
		when(login.authenticate(any())).thenThrow(new InvalidCredentialsException());
		mvc.perform(post("/api/v1/auth/session").session(session).header(csrfHeader, csrfToken)
				.contentType("application/json").content(CREDENTIALS)).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
		assertThat(session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)).isNull();
		mvc.perform(get("/api/v1/business-settings").session(session)).andExpect(status().isUnauthorized());
	}


	@Test
	void loginRequiresCsrfBeforeCheckingCredentials() throws Exception {
		mvc.perform(post("/api/v1/auth/session").session(session).contentType("application/json").content(CREDENTIALS))
				.andExpect(status().isForbidden());
		verifyNoInteractions(login);
	}


	@Test
	void malformedCredentialsFailValidationBeforeService() throws Exception {
		mvc.perform(post("/api/v1/auth/session").session(session).header(csrfHeader, csrfToken)
				.contentType("application/json").content("{\"phone\":\"0901234567\"}"))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(login);
	}
}
