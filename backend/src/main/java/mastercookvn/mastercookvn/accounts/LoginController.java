package mastercookvn.mastercookvn.accounts;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.ApiAccess;
import mastercookvn.mastercookvn.security.LoginSession;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@RestController
@Profile("api")
@Tag(name = "01. Accounts")
public class LoginController {
	private final AccountLoginService service;

	private final LoginSession sessions;

	public LoginController(AccountLoginService service, LoginSession sessions) {
		this.service = service;
		this.sessions = sessions;
	}


	@PostMapping("/api/v1/auth/session")
	@Operation(summary = "Sign in", description = "Verifies phone and password, loads assigned roles, and creates a cookie session. Requires a CSRF token. Invalid credentials and locked accounts receive the same error. Fetch a fresh CSRF token after success.")
	@ApiAccess(rules = "UC-TK-02; BR02; TS27")
	public AccountView signIn(@Valid @RequestBody SignIn credentials, HttpServletRequest request,
			HttpServletResponse response) {
		AccountView account = service.authenticate(credentials);
		sessions.establish(account, request, response);
		return account;
	}
}
