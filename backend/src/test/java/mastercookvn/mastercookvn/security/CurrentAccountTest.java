package mastercookvn.mastercookvn.security;

import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.InvalidCredentialsException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.assertj.core.api.Assertions.*;

class CurrentAccountTest {
	private final SecurityCurrentAccount current = new SecurityCurrentAccount();

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void authenticatedAccountPrincipalProvidesTheServerIdentity() {
		UUID id = UUID.randomUUID();
		SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
				.authenticated(new AccountPrincipal(id), null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
		assertThat(current.accountId()).contains(id);
		assertThat(current.requireAccountId()).isEqualTo(id);
	}


	@Test
	void missingAnonymousUnauthenticatedAndWrongPrincipalsFailClosed() {
		assertRejected();
		SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken("anonymous",
				new AccountPrincipal(UUID.randomUUID()), List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
		assertRejected();
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.unauthenticated(new AccountPrincipal(UUID.randomUUID()), null));
		assertRejected();
		SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
				UUID.randomUUID().toString(), null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
		assertRejected();
		SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
				.authenticated(new AccountPrincipal(null), null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
		assertRejected();
	}


	private void assertRejected() {
		assertThat(current.accountId()).isEmpty();
		assertThatThrownBy(current::requireAccountId).isInstanceOf(InvalidCredentialsException.class);
	}
}
