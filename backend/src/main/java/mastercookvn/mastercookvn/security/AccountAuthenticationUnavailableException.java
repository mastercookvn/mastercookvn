package mastercookvn.mastercookvn.security;

import org.springframework.security.core.AuthenticationException;

public final class AccountAuthenticationUnavailableException extends AuthenticationException {
	public AccountAuthenticationUnavailableException(Throwable cause) {
		super("Account authentication unavailable", cause);
	}
}
