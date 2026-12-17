package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
public class AccountService implements AccountOperations {
	private final AccountDirectoryService directory;

	private final InternalAccountService internal;

	private final AccountSecurityService security;

	private final AccountAdministration administration;

	@Lazy
	public AccountService(AccountDirectoryService directory, InternalAccountService internal,
			AccountSecurityService security, AccountAdministration administration) {
		this.directory = directory;
		this.internal = internal;
		this.security = security;
		this.administration = administration;
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page) {
		return directory.accounts(q, role, locked, page);
	}


	@Override
	@Transactional
	public AccountView createAccount(CreateInternalAccount request) {
		return internal.create(administration.begin(null), request);
	}


	@Override
	@Transactional(readOnly = true)
	public AccountView account(UUID accountId) {
		return directory.account(accountId);
	}


	@Override
	@Transactional
	public AccountView updateAccount(UUID accountId, UpdateAccount request) {
		return internal.update(administration.begin(accountId), accountId, request);
	}


	@Override
	@Transactional
	public AccountView lock(UUID accountId, AccountLock request) {
		return security.lock(administration.begin(accountId), accountId, request);
	}


	@Override
	@Transactional
	public void reset(UUID accountId, ResetPassword request) {
		security.reset(administration.begin(accountId), accountId, request);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<CustomerView> customers(String q, String phone, PageQuery page) {
		return directory.customers(q, phone, page);
	}
}
