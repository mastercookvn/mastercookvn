package mastercookvn.mastercookvn.accounts;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AccountAdministrationContractTest {
	@Test
	void updateAcceptsAnEmptyInternalSetButRejectsMissingRolesAndOversizedPages() throws Exception {
		AccountOperations operations = mock(AccountOperations.class);
		var mvc = MockMvcBuilders.standaloneSetup(new AccountController(operations))
				.setControllerAdvice(new ApiExceptionHandler()).build();
		UUID id = UUID.randomUUID();
		mvc.perform(put("/api/v1/accounts/" + id).contentType(MediaType.APPLICATION_JSON).content("""
				{"displayName":"Khách hàng","phone":"0901234567","roles":[]}
				""")).andExpect(status().isOk());
		verify(operations).updateAccount(eq(id), argThat(request -> request.roles().isEmpty()));
		clearInvocations(operations);
		mvc.perform(put("/api/v1/accounts/" + id).contentType(MediaType.APPLICATION_JSON).content("""
				{"displayName":"Khách hàng","phone":"0901234567"}
				""")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/accounts").param("size", "101")).andExpect(status().isBadRequest());
		mvc.perform(post("/api/v1/accounts").contentType(MediaType.APPLICATION_JSON).content("""
				{"displayName":"Nhân viên","phone":"0901234567","temporaryPassword":"temporary-password","roles":[]}
				""")).andExpect(status().isBadRequest());
		verifyNoInteractions(operations);
	}
}
