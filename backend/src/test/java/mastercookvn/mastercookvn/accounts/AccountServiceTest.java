package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos.AccountLock;
import mastercookvn.mastercookvn.accounts.AccountDtos.AccountView;
import mastercookvn.mastercookvn.accounts.AccountDtos.CreateInternalAccount;
import mastercookvn.mastercookvn.accounts.AccountDtos.ResetPassword;
import mastercookvn.mastercookvn.accounts.AccountDtos.UpdateAccount;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.staffing.StaffRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

class AccountServiceTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final RoleRepository roles = mock(RoleRepository.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private final TokenLifecycleService tokens = mock(TokenLifecycleService.class);

	private final CurrentAccount currentAccount = mock(CurrentAccount.class);

	private final UUID actorId = UUID.randomUUID();

	private final UUID accountId = UUID.randomUUID();

	private AccountService service;

	@BeforeEach
	void setUp() {
		service = new AccountService(accounts, mock(CustomerRepository.class), roles, mock(StaffRepository.class),
				passwords, audit, tokens, currentAccount);
		when(currentAccount.requireAccountId()).thenReturn(actorId);
		when(passwords.encode("temporary-pass")).thenReturn("{bcrypt}encoded");
		when(roles.findByCodeForUpdate(RoleCode.BRANCH_MANAGER)).thenReturn(Optional.of(new Role()));
	}


	@Test
	void createsAccountWithNormalizedIdentityAndOnlyTheRequestedInternalRoles() {
		when(accounts.saveAndFlush(any())).thenAnswer(invocation -> persisted(invocation.getArgument(0)));
		when(accounts.assignRole(eq(accountId), any())).thenReturn(1);

		AccountView view = service.createAccount(new CreateInternalAccount("  Trần   Kế Toán ", "+84 912 345 678",
				"temporary-pass", Set.of(ApiTypes.Role.ACCOUNTANT, ApiTypes.Role.STOREKEEPER), null));

		ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
		verify(accounts).saveAndFlush(saved.capture());
		assertThat(saved.getValue().getPhone()).isEqualTo("0912345678");
		assertThat(saved.getValue().getDisplayName()).isEqualTo("Trần Kế Toán");
		assertThat(saved.getValue().getPasswordHash()).isEqualTo("{bcrypt}encoded");
		assertThat(saved.getValue().getStatus()).isEqualTo(Account.ACTIVE_STATUS);
		verify(accounts).assignRole(accountId, RoleCode.ACCOUNTANT.name());
		verify(accounts).assignRole(accountId, RoleCode.STOREKEEPER.name());
		verify(accounts, never()).assignRole(accountId, RoleCode.CUSTOMER.name());
		verify(audit).record(actorId, accountId, AccountSecurityAudit.Action.CREATE_INTERNAL_ACCOUNT);
		assertThat(view.roles()).containsExactlyInAnyOrder(ApiTypes.Role.ACCOUNTANT, ApiTypes.Role.STOREKEEPER);
	}


	@Test
	void refusesToGrantTheCustomerRoleThroughTheInternalEndpoint() {
		assertThatThrownBy(() -> service.createAccount(
				new CreateInternalAccount("An", "0912345678", "temporary-pass", Set.of(ApiTypes.Role.CUSTOMER), null)))
				.isInstanceOf(InternalRoleRequiredException.class);
		verify(accounts, never()).saveAndFlush(any());
	}


	@Test
	void refusesAPhoneThatAlreadyBelongsToAnAccount() {
		when(accounts.existsByPhone("0912345678")).thenReturn(true);

		assertThatThrownBy(() -> service.createAccount(new CreateInternalAccount("An", "0912345678", "temporary-pass",
				Set.of(ApiTypes.Role.CONSULTANT), null))).isInstanceOf(AccountPhoneConflictException.class);
	}


	@Test
	void refusesAWeakTemporaryPassword() {
		assertThatThrownBy(() -> service.createAccount(
				new CreateInternalAccount("An", "0912345678", "short", Set.of(ApiTypes.Role.CONSULTANT), null)))
				.isInstanceOf(PasswordPolicyViolationException.class);
	}


	@Test
	void refusesToRemoveTheLastActiveBranchManagerRole() {
		existingAccount("0900000001");
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));
		when(accounts.countActiveWithRoleExcept(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS, accountId))
				.thenReturn(0L);

		assertThatThrownBy(() -> service.updateAccount(accountId,
				new UpdateAccount("Quản lý", "0900000001", Set.of(ApiTypes.Role.CONSULTANT), null)))
				.isInstanceOf(LastBranchManagerException.class);
		verify(accounts, never()).deleteInternalRoles(any(), any());
	}


	@Test
	void changesRolesAndRevokesTokensSoThePermissionsApplyImmediately() {
		existingAccount("0900000002");
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		when(accounts.assignRole(accountId, RoleCode.ACCOUNTANT.name())).thenReturn(1);

		AccountView view = service.updateAccount(accountId,
				new UpdateAccount("Nhân viên", "0900000002", Set.of(ApiTypes.Role.ACCOUNTANT), null));

		verify(accounts).deleteInternalRoles(accountId, RoleCode.CUSTOMER.name());
		verify(tokens).revokeAll(accountId);
		verify(audit).record(actorId, accountId, AccountSecurityAudit.Action.UPDATE_ACCOUNT);
		assertThat(view.roles()).containsExactly(ApiTypes.Role.ACCOUNTANT);
	}


	@Test
	void keepsTheCustomerRoleOfALinkedCustomerWhenInternalRolesChange() {
		Account account = existingAccount("0900000003");
		account.setCustomer(new Customer());
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));
		when(accounts.assignRole(accountId, RoleCode.STOREKEEPER.name())).thenReturn(1);

		AccountView view = service.updateAccount(accountId,
				new UpdateAccount("Khách", "0900000003", Set.of(ApiTypes.Role.STOREKEEPER), null));

		assertThat(view.roles()).containsExactlyInAnyOrder(ApiTypes.Role.CUSTOMER, ApiTypes.Role.STOREKEEPER);
		verify(accounts, never()).assignRole(accountId, RoleCode.CUSTOMER.name());
	}


	@Test
	void leavesTokensAloneWhenOnlyProfileFieldsChange() {
		existingAccount("0900000004");
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT));

		service.updateAccount(accountId,
				new UpdateAccount("Tên mới", "0900000004", Set.of(ApiTypes.Role.CONSULTANT), null));

		verify(tokens, never()).revokeAll(any());
		verify(accounts, never()).deleteInternalRoles(any(), any());
	}


	@Test
	void refusesToChangeThePhoneOfAnAccountLinkedToACustomerProfile() {
		Account account = existingAccount("0900000005");
		account.setCustomer(new Customer());
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CUSTOMER));

		assertThatThrownBy(() -> service.updateAccount(accountId,
				new UpdateAccount("Khách", "0900000006", Set.of(ApiTypes.Role.CONSULTANT), null)))
				.isInstanceOf(CustomerLinkedPhoneException.class);
	}


	@Test
	void lockingRevokesTokensAndUnlockingResetsTheFailureCounter() {
		Account account = existingAccount("0900000007");
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.CONSULTANT));

		AccountView locked = service.lock(accountId, new AccountLock(true));
		assertThat(locked.locked()).isTrue();
		verify(tokens).revokeAll(accountId);
		verify(audit).record(actorId, accountId, AccountSecurityAudit.Action.LOCK_ACCOUNT);

		account.setFailedLoginAttempts(5);
		AccountView unlocked = service.lock(accountId, new AccountLock(false));
		assertThat(unlocked.locked()).isFalse();
		assertThat(account.getFailedLoginAttempts()).isZero();
		verify(audit).record(actorId, accountId, AccountSecurityAudit.Action.UNLOCK_ACCOUNT);
	}


	@Test
	void refusesToLockTheLastActiveBranchManager() {
		existingAccount("0900000008");
		when(accounts.findRoleCodes(accountId)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));

		assertThatThrownBy(() -> service.lock(accountId, new AccountLock(true)))
				.isInstanceOf(LastBranchManagerException.class);
		verify(tokens, never()).revokeAll(any());
	}


	@Test
	void resettingAPasswordStoresTheHashAndRevokesTokens() {
		Account account = existingAccount("0900000009");

		service.reset(accountId, new ResetPassword("temporary-pass"));

		assertThat(account.getPasswordHash()).isEqualTo("{bcrypt}encoded");
		verify(tokens).revokeAll(accountId);
		verify(audit).record(actorId, accountId, AccountSecurityAudit.Action.RESET_PASSWORD);
	}


	@Test
	void reportsAnUnknownAccount() {
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.reset(accountId, new ResetPassword("temporary-pass")))
				.isInstanceOf(AccountNotFoundException.class);
	}


	private Account existingAccount(String phone) {
		Account account = persisted(new Account());
		account.setPhone(phone);
		account.setDisplayName("Hiện có");
		account.setStatus(Account.ACTIVE_STATUS);
		account.setPasswordHash("{bcrypt}old");
		when(accounts.findForUpdate(accountId)).thenReturn(Optional.of(account));
		when(accounts.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		return account;
	}


	private Account persisted(Account account) {
		Account spied = spy(account);
		doReturn(accountId).when(spied).getId();
		return spied;
	}
}
