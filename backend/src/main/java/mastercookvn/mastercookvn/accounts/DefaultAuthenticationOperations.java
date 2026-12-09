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

	private final AccountRepository accounts;

	public DefaultAuthenticationOperations(AccountLoginService login, TokenLifecycleService tokens,
			CurrentAccount actor, AccountRepository accounts) {
		this.login = login;
		this.tokens = tokens;
		this.actor = actor;
		this.accounts = accounts;
	}


	@Override
	public LoginTokens register(RegisterCustomer request) {
		throw new NotImplementedException();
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
		var accountId = actor.requireAccountId();
		Account account = accounts.findById(accountId).orElseThrow(InvalidCredentialsException::new);
		if (!Account.ACTIVE_STATUS.equals(account.getStatus())) {
			throw new InvalidCredentialsException();
		}
		AccountView view = AccountViews.from(account, accounts.findRoleCodes(accountId));
		if (view.roles().isEmpty()) {
			throw new InvalidCredentialsException();
		}
		return view;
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
