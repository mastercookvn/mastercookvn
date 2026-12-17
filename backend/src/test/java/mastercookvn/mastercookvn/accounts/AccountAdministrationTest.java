package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import mastercookvn.mastercookvn.accounts.AccountDtos.CreateInternalAccount;
import mastercookvn.mastercookvn.accounts.AccountDtos.UpdateAccount;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.staffing.StaffRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AccountAdministrationTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final CurrentAccount actor = mock(CurrentAccount.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private final TokenLifecycleService tokens = mock(TokenLifecycleService.class);

	private final UUID actorId = UUID.randomUUID();

	private final UUID targetId = UUID.randomUUID();

	private final EntityManager entities = mock(EntityManager.class);

	private final StaffRepository staff = mock(StaffRepository.class);

	private AccountService service;

	@BeforeEach
	void setUp() {
		Query query = mock(Query.class);
		when(entities.createNativeQuery(anyString())).thenReturn(query);
		when(query.getSingleResult()).thenReturn(1);
		var passwords = mock(PasswordEncoder.class);
		service = new AccountService(new AccountDirectoryService(accounts, mock(CustomerRepository.class)),
				new InternalAccountService(accounts, staff, passwords, new AccountRoleChanges(accounts, tokens, audit)),
				new AccountSecurityService(accounts, passwords, tokens, audit),
				new AccountAdministration(new AccountAdministrationGuard(entities, accounts), actor));
		when(actor.requireAccountId()).thenReturn(actorId);
		when(accounts.findRoleCodes(actorId)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));
		Account manager = new Account();
		manager.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findForUpdate(actorId)).thenReturn(Optional.of(manager));
		when(accounts.findById(actorId)).thenReturn(Optional.of(manager));
	}


	@Test
	void actorWhoLostManagerPermissionsCannotCreateAnAccount() {
		when(accounts.findRoleCodes(actorId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		assertThatThrownBy(() -> service.createAccount(CreateInternalAccount.builder().displayName("Nhân viên")
				.phone("0901234567").temporaryPassword("temporary-password").roles(Set.of(Role.CONSULTANT)).build()))
				.isInstanceOfSatisfying(ApplicationException.class,
						failure -> assertThat(failure.kind()).isEqualTo(ApplicationException.Kind.FORBIDDEN));
		verify(accounts, never()).saveAndFlush(any());
		verifyNoInteractions(audit, tokens);
	}


	@Test
	void removingAllInternalRolesPreservesTheCustomerIdentity() {
		Customer customer = new Customer();
		customer.setName("Khách hàng");
		customer.setPhone("0901234567");
		customer.setNotes("Existing history");
		Account target = target();
		target.setCustomer(customer);
		when(accounts.findRoleCodes(targetId)).thenReturn(Set.of(RoleCode.CUSTOMER, RoleCode.CONSULTANT));
		when(accounts.saveAndFlush(target)).thenReturn(target);

		var result = service.updateAccount(targetId,
				UpdateAccount.builder().displayName("Khách hàng").phone("0901234567").roles(Set.of()).build());

		assertThat(result.roles()).containsExactly(Role.CUSTOMER);
		assertThat(target.getCustomer()).isSameAs(customer);
		assertThat(customer.getNotes()).isEqualTo("Existing history");
		verify(accounts).deleteInternalRoles(targetId, RoleCode.CUSTOMER.name());
		verify(tokens).revokeAll(targetId);
		verify(accounts, never()).assignRole(any(), any());
	}


	@Test
	void anAccountWithoutCustomerCannotLoseEveryRole() {
		target();
		when(accounts.findRoleCodes(targetId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		assertThatThrownBy(() -> service.updateAccount(targetId,
				UpdateAccount.builder().displayName("Nhân viên").phone("0901234567").roles(Set.of()).build()))
				.isInstanceOf(InternalRoleRequiredException.class);
		verify(accounts, never()).saveAndFlush(any());
		verifyNoInteractions(audit, tokens);
	}


	@Test
	void managerStatusIsRefreshedAfterAllLocksBeforeTheLastManagerDecision() {
		Account target = target();
		Account otherManager = new Account();
		otherManager.setStatus(Account.ACTIVE_STATUS);
		UUID otherId = UUID.randomUUID();
		when(accounts.findAccountIdsWithRole(RoleCode.BRANCH_MANAGER)).thenReturn(java.util.List.of(targetId, otherId));
		when(accounts.findForUpdate(otherId)).thenReturn(Optional.of(otherManager));
		when(accounts.findRoleCodes(targetId)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));
		doAnswer(invocation -> {
			otherManager.setStatus(Account.LOCKED_STATUS);
			return null;
		}).when(entities).refresh(otherManager);
		when(accounts.countActiveWithRoleExcept(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS, targetId))
				.thenAnswer(invocation -> Account.ACTIVE_STATUS.equals(otherManager.getStatus()) ? 1L : 0L);

		assertThatThrownBy(
				() -> service.updateAccount(targetId,
						UpdateAccount.builder().displayName("Quản lý").phone(target.getPhone())
								.roles(Set.of(Role.CONSULTANT)).build()))
				.isInstanceOf(LastBranchManagerException.class);
		var ordered = inOrder(accounts, entities);
		ordered.verify(entities).refresh(otherManager);
		ordered.verify(accounts).countActiveWithRoleExcept(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS, targetId);
		verify(accounts, never()).saveAndFlush(any());
	}


	@Test
	void actorLosingPermissionsWhileLocksAreAcquiredCannotWrite() {
		Account manager = accounts.findById(actorId).orElseThrow();
		doAnswer(invocation -> {
			manager.setStatus(Account.LOCKED_STATUS);
			return null;
		}).when(entities).refresh(manager);

		assertThatThrownBy(() -> service.createAccount(CreateInternalAccount.builder().displayName("Nhân viên")
				.phone("0901234567").temporaryPassword("temporary-password").roles(Set.of(Role.CONSULTANT)).build()))
				.isInstanceOf(AccountAdministrationDeniedException.class);
		verify(accounts, never()).saveAndFlush(any());
		verifyNoInteractions(audit, tokens);
	}


	@Test
	void staffLinkMustExistAndCannotBelongToAnotherAccount() {
		UUID staffId = UUID.randomUUID();
		Account target = target();
		when(accounts.findRoleCodes(targetId)).thenReturn(Set.of(RoleCode.CONSULTANT));
		UpdateAccount request = UpdateAccount.builder().displayName("Nhân viên").phone(target.getPhone())
				.roles(Set.of(Role.CONSULTANT)).staffId(staffId).build();
		assertThatThrownBy(() -> service.updateAccount(targetId, request))
				.isInstanceOf(AccountStaffNotFoundException.class);

		var profile = new mastercookvn.mastercookvn.staffing.Staff();
		when(staff.findForUpdate(staffId)).thenReturn(Optional.of(profile));
		when(accounts.findAccountIdByStaffId(staffId)).thenReturn(Optional.of(UUID.randomUUID()));
		assertThatThrownBy(() -> service.updateAccount(targetId, request))
				.isInstanceOf(AccountStaffConflictException.class);
		verify(accounts, never()).saveAndFlush(any());

		when(accounts.findAccountIdByStaffId(staffId)).thenReturn(Optional.of(targetId));
		when(accounts.saveAndFlush(target)).thenReturn(target);
		service.updateAccount(targetId, request);
		assertThat(target.getStaff()).isSameAs(profile);
		verify(tokens, never()).revokeAll(any());
	}


	private Account target() {
		Account account = spy(new Account());
		doReturn(targetId).when(account).getId();
		account.setPhone("0901234567");
		account.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findForUpdate(targetId)).thenReturn(Optional.of(account));
		return account;
	}
}
