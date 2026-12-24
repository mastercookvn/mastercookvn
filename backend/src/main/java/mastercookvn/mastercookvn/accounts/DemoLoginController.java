package mastercookvn.mastercookvn.accounts;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mastercookvn.mastercookvn.api.ApiAccess;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("api")
@RequestMapping("/api/v1/demo")
@Tag(name = "00. Demo")
public class DemoLoginController {
	private final DemoLoginService service;

	public DemoLoginController(DemoLoginService service) {
		this.service = service;
	}


	@GetMapping("/roles")
	@Operation(operationId = "listDemoRoles", summary = "List configured demo roles", description = "Lists roles mapped by the operator to existing accounts. No accounts are created automatically.")
	@ApiAccess(rules = "BR02; DEMO")
	public List<Role> roles() {
		return service.roles();
	}


	@PostMapping("/session/{role}")
	@Operation(operationId = "signInDemoRole", summary = "Sign in as a demo account", description = "Public learning feature. Issues normal tokens for the configured active account after checking its actual role. Requests use real permissions and may write to the database. No role is granted or impersonated.")
	@ApiAccess(rules = "BR02; DEMO")
	public AccountDtos.LoginTokens signIn(@PathVariable Role role) {
		return service.signIn(role);
	}
}
