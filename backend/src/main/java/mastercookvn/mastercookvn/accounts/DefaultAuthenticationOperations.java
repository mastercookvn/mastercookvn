package mastercookvn.mastercookvn.accounts;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class DefaultAuthenticationOperations implements AuthenticationOperations {
	private final AccountLoginService login;

	private final TokenLifecycleService tokens;

	private final AccountSelfService self;

	public DefaultAuthenticationOperations(AccountLoginService login, TokenLifecycleService tokens,
			AccountSelfService self) {
		this.login = login;
		this.tokens = tokens;
		this.self = self;
	}


	@Override
	@Transactional
	public LoginTokens register(RegisterCustomer request) {
		return tokens.issue(self.register(request));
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
		return self.current();
	}


	@Override
	public void changePassword(ChangePassword request) {
		self.changePassword(request);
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
