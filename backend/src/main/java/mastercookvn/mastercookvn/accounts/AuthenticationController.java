package mastercookvn.mastercookvn.accounts;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.ApiAccess;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1/auth")
@Tag(name = "01. Accounts")
public class AuthenticationController {
	private final AuthenticationOperations service;

	public AuthenticationController(AuthenticationOperations service) {
		this.service = service;
	}


	@PostMapping("/registrations")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(operationId = "registerCustomer", summary = "Register a customer", description = "Creates or links a customer profile by canonical phone number and matching name, without overwriting existing history. Creates a CUSTOMER account and returns access and refresh tokens in JSON for automatic sign-in. Already authenticated callers and conflicting profiles are rejected.")
	@ApiAccess(rules = "UC-TK-01; BR02")
	public LoginTokens register(@Valid @RequestBody RegisterCustomer request) {
		return service.register(request);
	}


	@PostMapping("/session")
	@Operation(operationId = "signIn", summary = "Sign in", description = "Verifies phone and password and returns a short-lived JWT access token and a rotating refresh token in JSON. Invalid credentials and locked accounts receive the same error. No authentication cookies are created.")
	@ApiAccess(rules = "UC-TK-02; BR02; TS27")
	public LoginTokens signIn(@Valid @RequestBody SignIn request) {
		return service.signIn(request);
	}


	@GetMapping("/session")
	@Operation(operationId = "currentAccount", summary = "Get the current account")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER}, rules = "UC-TK-02; BR02")
	public AccountView current() {
		return service.current();
	}


	@PutMapping("/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(operationId = "changePassword", summary = "Change the current password", description = "Verifies the current password, changes it and revokes every login token family, including the current one. Returns no replacement tokens; sign in again afterward.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER}, rules = "UC-TK-02; BR02")
	public void changePassword(@Valid @RequestBody ChangePassword request) {
		service.changePassword(request);
	}


	@PostMapping("/refresh")
	@Operation(operationId = "refreshAccess", summary = "Refresh access", description = "Consumes a refresh token and returns a replacement pair. Reusing a consumed token revokes the entire login token family. Concurrent refreshes must be serialized by the client.")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public LoginTokens refresh(@Valid @RequestBody RefreshCredentials credentials) {
		return service.refresh(credentials);
	}


	@DeleteMapping("/session")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(operationId = "signOut", summary = "Sign out", description = "Revokes the refresh token family, including its access tokens. Supply the refresh token in JSON. Unknown tokens are an idempotent no-op; an access token is not required.")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public void signOut(@Valid @RequestBody RefreshCredentials credentials) {
		service.signOut(credentials);
	}
}
