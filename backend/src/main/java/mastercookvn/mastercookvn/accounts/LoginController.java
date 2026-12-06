package mastercookvn.mastercookvn.accounts;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.ApiAccess;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@RestController
@Profile("api")
@Tag(name = "01. Accounts")
public class LoginController {
	private final AccountLoginService service;

	private final TokenLifecycleService tokens;

	public LoginController(AccountLoginService service, TokenLifecycleService tokens) {
		this.service = service;
		this.tokens = tokens;
	}


	@PostMapping("/api/v1/auth/session")
	@Operation(summary = "Sign in", description = "Verifies phone and password and returns a short-lived JWT access token and a rotating refresh token in JSON. Invalid credentials and locked accounts receive the same error. No authentication cookies are created.")
	@ApiAccess(rules = "UC-TK-02; BR02; TS27")
	public LoginTokens signIn(@Valid @RequestBody SignIn credentials) {
		AccountView account = service.authenticate(credentials);
		return tokens.issue(account.id());
	}


	@PostMapping("/api/v1/auth/refresh")
	@Operation(summary = "Refresh access", description = "Consumes a refresh token and returns a replacement pair. Reusing a consumed token revokes the entire login token family. Concurrent refreshes must be serialized by the client.")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public LoginTokens refresh(@Valid @RequestBody RefreshCredentials credentials) {
		return tokens.refresh(credentials);
	}


	@DeleteMapping("/api/v1/auth/session")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Sign out", description = "Revokes the refresh token family, including its access tokens. Supply the refresh token in JSON. Unknown tokens are an idempotent no-op; an access token is not required.")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public void signOut(@Valid @RequestBody RefreshCredentials credentials) {
		tokens.revoke(credentials);
	}
}
