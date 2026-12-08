package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class DefaultAuthenticationOperations implements AuthenticationOperations {
	private final AccountLoginService login;

	private final TokenLifecycleService tokens;

	public DefaultAuthenticationOperations(AccountLoginService login, TokenLifecycleService tokens) {
		this.login = login;
		this.tokens = tokens;
	}


	@Override
	public LoginTokens register(RegisterCustomer request) {
		throw new NotImplementedException();
	}


	@Override
	public LoginTokens signIn(SignIn request) {
		AccountView account = login.authenticate(request);
		return tokens.issue(account.id());
	}


	@Override
	public AccountView current() {
		throw new NotImplementedException();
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
