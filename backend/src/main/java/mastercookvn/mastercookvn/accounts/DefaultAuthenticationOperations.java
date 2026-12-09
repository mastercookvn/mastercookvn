package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class DefaultAuthenticationOperations implements AuthenticationOperations {
	private final AccountLoginService login;

	private final TokenLifecycleService tokens;

	private final CurrentAccount actor;

	private final AccountRegistrationService registration;

	public DefaultAuthenticationOperations(AccountLoginService login, TokenLifecycleService tokens,
			CurrentAccount actor, AccountRegistrationService registration) {
		this.login = login;
		this.tokens = tokens;
		this.actor = actor;
		this.registration = registration;
	}


	@Override
	@Transactional
	public LoginTokens register(RegisterCustomer request) {
		if (actor.accountId().isPresent()) {
			throw new AlreadyAuthenticatedException();
		}
		return tokens.issue(registration.register(request));
	}


	@Override
	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public LoginTokens signIn(SignIn request) {
		AccountView account = login.authenticate(request);
		return tokens.issue(account.id());
	}


	@Override
	@Transactional(readOnly = true)
	public AccountView current() {
		return login.current(actor.requireAccountId());
	}


	@Override
	public void changePassword(ChangePassword request) {
		throw new NotImplementedException();
	}


	@Override
	public LoginTokens refresh(RefreshCredentials credentials) {
		return tokens.refresh(credentials);
	}


	@Override
	public void signOut(RefreshCredentials credentials) {
		tokens.revoke(credentials);
	}
}
