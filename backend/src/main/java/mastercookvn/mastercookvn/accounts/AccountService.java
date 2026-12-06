package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
public class AccountService {
	public AccountView register(RegisterCustomer request) {
		throw new NotImplementedException();
	}


	public LoginTokens signIn(SignIn request) {
		throw new NotImplementedException();
	}


	public void signOut() {
		throw new NotImplementedException();
	}


	public AccountView session() {
		throw new NotImplementedException();
	}


	public void changePassword(ChangePassword request) {
		throw new NotImplementedException();
	}


	public PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page) {
		throw new NotImplementedException();
	}


	public AccountView createAccount(CreateInternalAccount request) {
		throw new NotImplementedException();
	}


	public AccountView account(UUID accountId) {
		throw new NotImplementedException();
	}


	public AccountView updateAccount(UUID accountId, UpdateAccount request) {
		throw new NotImplementedException();
	}


	public AccountView lock(UUID accountId, AccountLock request) {
		throw new NotImplementedException();
	}


	public void reset(UUID accountId, ResetPassword request) {
		throw new NotImplementedException();
	}


	public PageResponse<CustomerView> customers(String q, String phone, PageQuery page) {
		throw new NotImplementedException();
	}
}
