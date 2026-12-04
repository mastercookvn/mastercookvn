package mastercookvn.mastercookvn.accounts;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mastercookvn.mastercookvn.api.ApiAccess;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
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
	@Operation(summary = "Sign in", description = "Contract review only: returns 501 without checking credentials or creating a session. The separate api profile implements phone/password login.")
	@ApiAccess(rules = "UC-TK-02; BR02; TS27")
	public AccountView signIn(@Valid @RequestBody SignIn request) {
		return service.signIn(request);
	}
}
