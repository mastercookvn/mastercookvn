package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

public interface AuthenticationOperations {
	LoginTokens register(RegisterCustomer request);


	LoginTokens signIn(SignIn request);


	AccountView current();


	void changePassword(ChangePassword request);


	LoginTokens refresh(RefreshCredentials credentials);


	void signOut(RefreshCredentials credentials);
}
