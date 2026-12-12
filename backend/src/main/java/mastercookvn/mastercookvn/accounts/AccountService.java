package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

import java.util.EnumSet;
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
import mastercookvn.mastercookvn.staffing.Staff;
import mastercookvn.mastercookvn.staffing.StaffRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
public class AccountService implements AccountOperations {
	private static final Set<String> ACCOUNT_SORT_FIELDS = Set.of("displayName", "phone");

	private static final Set<String> CUSTOMER_SORT_FIELDS = Set.of("name", "phone");

	private final AccountRepository accounts;

	private final CustomerRepository customers;

	private final AccountAdministrationGuard guard;

	private final StaffRepository staff;

	private final PasswordEncoder passwords;

	private final AccountSecurityAudit audit;

	private final TokenLifecycleService tokens;

	private final CurrentAccount currentAccount;

	// Lazy: the DB-free api test contexts start without repository beans.
	@Lazy
	public AccountService(AccountRepository accounts, CustomerRepository customers, AccountAdministrationGuard guard,
			StaffRepository staff, PasswordEncoder passwords, AccountSecurityAudit audit, TokenLifecycleService tokens,
			CurrentAccount currentAccount) {
		this.accounts = accounts;
		this.customers = customers;
		this.guard = guard;
		this.staff = staff;
		this.passwords = passwords;
		this.audit = audit;
		this.tokens = tokens;
		this.currentAccount = currentAccount;
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("displayName"), ACCOUNT_SORT_FIELDS);
		RoleCode roleCode = role == null ? null : RoleCode.valueOf(role.name());
		Page<Account> found = accounts.search(SearchPatterns.contains(q), roleCode, locked, Account.ACTIVE_STATUS,
				pageable);
		Map<UUID, Set<RoleCode>> rolesByAccount = accounts
				.findRoleCodesByAccountIds(found.getContent().stream().map(Account::getId).toList()).stream()
				.collect(Collectors.groupingBy(AccountRoleCode::accountId,
						Collectors.mapping(AccountRoleCode::code, Collectors.toSet())));
		return PageQueries.toResponse(found,
				account -> AccountViews.from(account, rolesByAccount.getOrDefault(account.getId(), Set.of())));
	}


	@Override
	@Transactional
	public AccountView createAccount(CreateInternalAccount request) {
		UUID actorId = beginAdministration(null);
		Set<RoleCode> internalRoles = internalRoles(request.roles());
		if (internalRoles.isEmpty()) {
			throw new InternalRoleRequiredException();
		}
		String phone = AccountIdentityPolicy.normalizePhone(request.phone());
		AccountIdentityPolicy.validateNewPassword(request.temporaryPassword());
		if (accounts.existsByPhone(phone)) {
			throw new AccountPhoneConflictException();
		}

		Account account = new Account();
		account.setPhone(phone);
		account.setDisplayName(AccountIdentityPolicy.normalizeName(request.displayName()));
		account.setPasswordHash(passwords.encode(request.temporaryPassword()));
		account.setStatus(Account.ACTIVE_STATUS);
		account.setStaff(linkedStaff(request.staffId(), null));
		account = saveAndFlush(account);
		AccountRoleAssignments.assignInternal(account, internalRoles, accounts);
		audit.record(actorId, account.getId(), AccountSecurityAudit.Action.CREATE_INTERNAL_ACCOUNT);
		return AccountViews.from(account, internalRoles);
	}


	@Override
	@Transactional(readOnly = true)
	public AccountView account(UUID accountId) {
		Account account = accounts.findById(accountId).orElseThrow(AccountNotFoundException::new);
		return AccountViews.from(account, accounts.findRoleCodes(accountId));
	}


	@Override
	@Transactional
	public AccountView updateAccount(UUID accountId, UpdateAccount request) {
		UUID actorId = beginAdministration(accountId);
		Set<RoleCode> internalRoles = internalRoles(request.roles());
		String phone = AccountIdentityPolicy.normalizePhone(request.phone());
		Account account = accounts.findForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
		Set<RoleCode> currentRoles = accounts.findRoleCodes(accountId);
		if (internalRoles.isEmpty() && !currentRoles.contains(RoleCode.CUSTOMER)) {
			throw new InternalRoleRequiredException();
		}
		if (currentRoles.contains(RoleCode.CUSTOMER) && account.getCustomer() == null) {
			throw new IllegalStateException("CUSTOMER requires a linked customer");
		}
		if (account.getCustomer() != null && !phone.equals(account.getPhone())) {
			throw new CustomerLinkedPhoneException();
		}
		if (isActiveBranchManager(account, currentRoles) && !internalRoles.contains(RoleCode.BRANCH_MANAGER)) {
			requireAnotherActiveBranchManager(accountId);
		}

		account.setPhone(phone);
		account.setDisplayName(AccountIdentityPolicy.normalizeName(request.displayName()));
		account.setStaff(linkedStaff(request.staffId(), accountId));
		account = saveAndFlush(account);

		Set<RoleCode> resultingRoles = EnumSet.copyOf(internalRoles);
		if (currentRoles.contains(RoleCode.CUSTOMER)) {
			resultingRoles.add(RoleCode.CUSTOMER);
		}
		if (!resultingRoles.equals(currentRoles)) {
			accounts.deleteInternalRoles(accountId, RoleCode.CUSTOMER.name());
			AccountRoleAssignments.assignInternal(account, internalRoles, accounts);
			tokens.revokeAll(accountId);
		}
		audit.record(actorId, accountId, AccountSecurityAudit.Action.UPDATE_ACCOUNT);
		return AccountViews.from(account, resultingRoles);
	}


	@Override
	@Transactional
	public AccountView lock(UUID accountId, AccountLock request) {
		UUID actorId = beginAdministration(accountId);
		Account account = accounts.findForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
		Set<RoleCode> currentRoles = accounts.findRoleCodes(accountId);
		AccountSecurityAudit.Action action;
		if (request.locked()) {
			if (isActiveBranchManager(account, currentRoles)) {
				requireAnotherActiveBranchManager(accountId);
			}
			account.setStatus(Account.LOCKED_STATUS);
			tokens.revokeAll(accountId);
			action = AccountSecurityAudit.Action.LOCK_ACCOUNT;
		} else {
			account.setStatus(Account.ACTIVE_STATUS);
			account.setFailedLoginAttempts(0);
			action = AccountSecurityAudit.Action.UNLOCK_ACCOUNT;
		}
		accounts.save(account);
		audit.record(actorId, accountId, action);
		return AccountViews.from(account, currentRoles);
	}


	@Override
	@Transactional
	public void reset(UUID accountId, ResetPassword request) {
		UUID actorId = beginAdministration(accountId);
		AccountIdentityPolicy.validateNewPassword(request.temporaryPassword());
		Account account = accounts.findForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
		account.setPasswordHash(passwords.encode(request.temporaryPassword()));
		account.setFailedLoginAttempts(0);
		accounts.save(account);
		tokens.revokeAll(accountId);
		audit.record(actorId, accountId, AccountSecurityAudit.Action.RESET_PASSWORD);
	}


	@Override
	@Transactional(readOnly = true)
	public PageResponse<CustomerView> customers(String q, String phone, PageQuery page) {
		Pageable pageable = PageQueries.toPageable(page, Sort.Order.asc("name"), CUSTOMER_SORT_FIELDS);
		String normalizedPhone = phone == null || phone.isBlank() ? null : AccountIdentityPolicy.normalizePhone(phone);
		return PageQueries.toResponse(customers.search(SearchPatterns.contains(q), normalizedPhone, pageable),
				customer -> new CustomerView(customer.getId(), customer.getName(), customer.getPhone(),
						customer.getContactAddress(), customer.getNotes()));
	}


	private static Set<RoleCode> internalRoles(Set<Role> requested) {
		if (requested == null || requested.stream().anyMatch(java.util.Objects::isNull)
				|| requested.contains(Role.CUSTOMER)) {
			throw new InternalRoleRequiredException();
		}
		return requested.stream().map(role -> RoleCode.valueOf(role.name()))
				.collect(Collectors.toCollection(() -> EnumSet.noneOf(RoleCode.class)));
	}


	private Staff linkedStaff(UUID staffId, UUID accountId) {
		if (staffId == null) {
			return null;
		}
		Staff linked = staff.findForUpdate(staffId).orElseThrow(AccountStaffNotFoundException::new);
		if (accounts.findAccountIdByStaffId(staffId).filter(id -> !id.equals(accountId)).isPresent()) {
			throw new AccountStaffConflictException();
		}
		return linked;
	}


	private Account saveAndFlush(Account account) {
		try {
			return accounts.saveAndFlush(account);
		} catch (DataIntegrityViolationException failure) {
			throw AccountConstraintViolations.translate(failure);
		}
	}


	private static boolean isActiveBranchManager(Account account, Set<RoleCode> roles) {
		return Account.ACTIVE_STATUS.equals(account.getStatus()) && roles.contains(RoleCode.BRANCH_MANAGER);
	}


	private void requireAnotherActiveBranchManager(UUID leavingAccountId) {
		if (accounts.countActiveWithRoleExcept(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS, leavingAccountId) < 1) {
			throw new LastBranchManagerException();
		}
	}


	private UUID beginAdministration(UUID targetId) {
		UUID actorId = currentAccount.requireAccountId();
		guard.lock();
		guard.lockManagerAccountsAndTargets(
				targetId == null || actorId.equals(targetId) ? Set.of(actorId) : Set.of(actorId, targetId));
		guard.requireManager(actorId);
		return actorId;
	}
}
