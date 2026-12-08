package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api-review")
public class ReviewAuthenticationOperations implements AuthenticationOperations {
	@Override
	public LoginTokens register(RegisterCustomer request) {
		throw new NotImplementedException();
	}


	@Override
	public LoginTokens signIn(SignIn request) {
		throw new NotImplementedException();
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
		throw new NotImplementedException();
	}


	@Override
	public void signOut(RefreshCredentials credentials) {
		throw new NotImplementedException();
	}
}
