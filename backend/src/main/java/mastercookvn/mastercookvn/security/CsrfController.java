package mastercookvn.mastercookvn.security;

import mastercookvn.mastercookvn.api.ApiAccess;
import org.springframework.context.annotation.Profile;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
public class CsrfController {
	public record CsrfView(String token, String headerName, String parameterName) {
	}

	@GetMapping("/api/v1/auth/csrf")
	@ApiAccess(rules = "UC-TK-02; BR02")
	public CsrfView csrf(CsrfToken token) {
		return new CsrfView(token.getToken(), token.getHeaderName(), token.getParameterName());
	}
}
