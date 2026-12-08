package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api-review")
public class ReviewAccountOperations implements AccountOperations {
	@Override
	public PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page) {
		throw new NotImplementedException();
	}


	@Override
	public AccountView createAccount(CreateInternalAccount request) {
		throw new NotImplementedException();
	}


	@Override
	public AccountView account(UUID accountId) {
		throw new NotImplementedException();
	}


	@Override
	public AccountView updateAccount(UUID accountId, UpdateAccount request) {
		throw new NotImplementedException();
	}


	@Override
	public AccountView lock(UUID accountId, AccountLock request) {
		throw new NotImplementedException();
	}


	@Override
	public void reset(UUID accountId, ResetPassword request) {
		throw new NotImplementedException();
	}


	@Override
	public PageResponse<CustomerView> customers(String q, String phone, PageQuery page) {
		throw new NotImplementedException();
	}
}
