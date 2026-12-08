package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

public interface AccountOperations {
	PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page);


	AccountView createAccount(CreateInternalAccount request);


	AccountView account(UUID accountId);


	AccountView updateAccount(UUID accountId, UpdateAccount request);


	AccountView lock(UUID accountId, AccountLock request);


	void reset(UUID accountId, ResetPassword request);


	PageResponse<CustomerView> customers(String q, String phone, PageQuery page);
}
