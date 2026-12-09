package mastercookvn.mastercookvn.security;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.accounts.InvalidCredentialsException;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class SecurityCurrentAccount implements CurrentAccount {
	private final AuthenticationTrustResolver trust = new AuthenticationTrustResolverImpl();

	@Override
	public Optional<UUID> accountId() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (!trust.isAuthenticated(authentication)
				|| !(authentication.getPrincipal() instanceof AccountPrincipal principal)) {
			return Optional.empty();
		}
		return Optional.ofNullable(principal.accountId());
	}


	@Override
	public UUID requireAccountId() {
		return accountId().orElseThrow(InvalidCredentialsException::new);
	}
}
