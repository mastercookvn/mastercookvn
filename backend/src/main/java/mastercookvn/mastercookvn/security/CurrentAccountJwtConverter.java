package mastercookvn.mastercookvn.security;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.TokenLifecycleService;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class CurrentAccountJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {
	private final TokenLifecycleService tokens;

	public CurrentAccountJwtConverter(TokenLifecycleService tokens) {
		this.tokens = tokens;
	}


	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		UUID accountId;
		UUID sessionId;
		try {
			accountId = UUID.fromString(jwt.getSubject());
			sessionId = UUID.fromString(jwt.getClaimAsString("sid"));
		} catch (IllegalArgumentException | NullPointerException exception) {
			throw new BadCredentialsException("Invalid token", exception);
		}
		try {
			var account = tokens.authenticate(accountId, sessionId);
			var authorities = account.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
					.toList();
			return UsernamePasswordAuthenticationToken.authenticated(new AccountPrincipal(account.id()), null,
					authorities);
		} catch (AuthenticationException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			throw new AccountAuthenticationUnavailableException(exception);
		}
	}
}
