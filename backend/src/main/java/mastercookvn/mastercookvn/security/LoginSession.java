package mastercookvn.mastercookvn.security;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mastercookvn.mastercookvn.accounts.AccountDtos.AccountView;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class LoginSession {
	private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

	private final CompositeSessionAuthenticationStrategy sessions = new CompositeSessionAuthenticationStrategy(
			List.of(new ChangeSessionIdAuthenticationStrategy(),
					new CsrfAuthenticationStrategy(new HttpSessionCsrfTokenRepository())));

	public void establish(AccountView account, HttpServletRequest request, HttpServletResponse response) {
		var authorities = account.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
				.toList();
		var authentication = UsernamePasswordAuthenticationToken.authenticated(new AccountPrincipal(account.id()), null,
				authorities);
		sessions.onAuthentication(authentication, request, response);
		var strategy = SecurityContextHolder.getContextHolderStrategy();
		var context = strategy.createEmptyContext();
		context.setAuthentication(authentication);
		contexts.saveContext(context, request, response);
		strategy.setContext(context);
	}
}
