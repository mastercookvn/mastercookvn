package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.PageResponse;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.persistence.PageQueries;
import mastercookvn.mastercookvn.persistence.SearchPatterns;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class AccountDirectoryService {
	private static final Set<String> ACCOUNT_SORT_FIELDS = Set.of("displayName", "phone");

	private static final Set<String> CUSTOMER_SORT_FIELDS = Set.of("name", "phone");

	private final AccountRepository accounts;

	private final CustomerRepository customers;

	public AccountDirectoryService(AccountRepository accounts, CustomerRepository customers) {
		this.accounts = accounts;
		this.customers = customers;
	}


	public PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("displayName"), ACCOUNT_SORT_FIELDS);
		RoleCode roleCode = role == null ? null : RoleCode.valueOf(role.name());
		Page<Account> found = accounts.search(SearchPatterns.contains(q), roleCode, locked, pageable);
		Map<UUID, Set<RoleCode>> rolesByAccount = accounts
				.findRoleCodesByAccountIds(found.getContent().stream().map(Account::getId).toList()).stream()
				.collect(Collectors.groupingBy(AccountRoleCode::accountId,
						Collectors.mapping(AccountRoleCode::code, Collectors.toSet())));
		return PageQueries.toResponse(found,
				account -> AccountViews.from(account, rolesByAccount.getOrDefault(account.getId(), Set.of())));
	}


	public AccountView account(UUID accountId) {
		Account account = accounts.findById(accountId).orElseThrow(AccountNotFoundException::new);
		return AccountViews.from(account, accounts.findRoleCodes(accountId));
	}


	public PageResponse<CustomerView> customers(String q, String phone, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), CUSTOMER_SORT_FIELDS);
		String normalizedPhone = phone == null || phone.isBlank() ? null : AccountIdentityPolicy.normalizePhone(phone);
		return PageQueries.toResponse(customers.search(SearchPatterns.contains(q), normalizedPhone, pageable),
				customer -> new CustomerView(customer.getId(), customer.getName(), customer.getPhone(),
						customer.getContactAddress(), customer.getNotes()));
	}
}
