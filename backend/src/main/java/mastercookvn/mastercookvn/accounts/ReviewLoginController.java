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
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@RestController
@Profile("api-review")
@Tag(name = "01. Accounts")
public class ReviewLoginController {
	private final AccountService service;

	public ReviewLoginController(AccountService service) {
		this.service = service;
	}


	@PostMapping("/api/v1/auth/session")
	@Operation(summary = "Sign in", description = "Contract review only: returns 501 without checking credentials or issuing tokens. The separate api profile implements JWT login.")
	@ApiAccess(rules = "UC-TK-02; BR02; TS27")
	public LoginTokens signIn(@Valid @RequestBody SignIn request) {
		return service.signIn(request);
	}


	@PostMapping("/api/v1/auth/refresh")
	@Operation(summary = "Refresh access", description = "Returns a replacement token pair. Review mode does not issue tokens.")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public LoginTokens refresh(@Valid @RequestBody RefreshCredentials credentials) {
		throw new NotImplementedException();
	}


	@DeleteMapping("/api/v1/auth/session")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Sign out", description = "Revokes the supplied refresh token family. Review mode does not revoke tokens.")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public void signOut(@Valid @RequestBody RefreshCredentials credentials) {
		service.signOut();
	}
}
