package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class BootstrapAdminServiceTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final AccountAdministrationGuard guard = mock(AccountAdministrationGuard.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private final RefreshSessionRepository families = mock(RefreshSessionRepository.class);

	private final Clock clock = Clock.fixed(Instant.parse("2026-12-12T00:00:00Z"), ZoneOffset.UTC);

	private final UUID id = UUID.randomUUID();

	private BootstrapAdminService service;

	@BeforeEach
	void setUp() {
		service = new BootstrapAdminService(accounts, guard,
				new BootstrapAccountWriter(accounts, passwords, audit, new RefreshFamilyRevocation(families, clock)));
		when(passwords.encode("new-password")).thenReturn("{bcrypt}encoded");
		when(accounts.saveAndFlush(any())).thenAnswer(invocation -> {
			Account account = spy((Account) invocation.getArgument(0));
			doReturn(id).when(account).getId();
			return account;
		});
		when(accounts.assignRole(id, RoleCode.BRANCH_MANAGER.name())).thenReturn(1);
	}


	@Test
	void provisionsOnlyTheFirstManagerAndRecordsAnOperatorEvent() {
		assertThat(service.provision(
				new BootstrapAdminService.ProvisionManager(" Quản   lý ", "+84 900 000 001", "new-password")))
				.isEqualTo(id);
		var order = inOrder(guard, accounts, audit);
		order.verify(guard).lock();
		order.verify(guard).lockManagerAccountsAndTargets(Set.of());
		order.verify(guard).managerWasAssigned();
		order.verify(accounts).findAccountIdsWithRole(RoleCode.BRANCH_MANAGER);
		order.verify(accounts).existsByPhone("0900000001");
		order.verify(accounts).saveAndFlush(argThat(account -> account.getDisplayName().equals("Quản lý")
				&& account.getPhone().equals("0900000001") && account.getPasswordHash().equals("{bcrypt}encoded")
				&& account.getStatus().equals(Account.ACTIVE_STATUS)));
		order.verify(accounts).assignRole(id, RoleCode.BRANCH_MANAGER.name());
		order.verify(audit).record(null, id, AccountSecurityAudit.Action.BOOTSTRAP_BRANCH_MANAGER);
	}


	@Test
	void neverReprovisionsAfterHistoricalManagerAssignments() {
		when(guard.managerWasAssigned()).thenReturn(true);
		assertThatThrownBy(() -> service
				.provision(new BootstrapAdminService.ProvisionManager("Manager", "0900000001", "new-password")))
				.isInstanceOf(BootstrapAdminDeniedException.class);
		verify(accounts, never()).saveAndFlush(any());
		verifyNoInteractions(passwords, audit, families);
	}


	@Test
	void refusesExistingManagersEvenWhenTheyAreLockedAndRejectsPhoneTakeover() {
		when(accounts.findAccountIdsWithRole(RoleCode.BRANCH_MANAGER)).thenReturn(List.of(id));
		assertThatThrownBy(() -> service
				.provision(new BootstrapAdminService.ProvisionManager("Manager", "0900000001", "new-password")))
				.isInstanceOf(BootstrapAdminDeniedException.class);
		when(accounts.findAccountIdsWithRole(RoleCode.BRANCH_MANAGER)).thenReturn(List.of());
		when(accounts.existsByPhone("0900000001")).thenReturn(true);
		assertThatThrownBy(() -> service
				.provision(new BootstrapAdminService.ProvisionManager("Manager", "0900000001", "new-password")))
				.isInstanceOf(AccountPhoneConflictException.class);
		verifyNoInteractions(passwords, audit, families);
	}


	@Test
	void recoversOnlyAnExistingManagerWithNoActiveManagerAndRevokesAllFamilies() {
		Account account = new Account();
		account.setStatus(Account.LOCKED_STATUS);
		account.setFailedLoginAttempts(5);
		when(accounts.findById(id)).thenReturn(java.util.Optional.of(account));
		when(accounts.findRoleCodes(id)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));
		RefreshSession laptop = new RefreshSession();
		RefreshSession phone = new RefreshSession();
		when(families.findAllForRevocation(id)).thenReturn(List.of(laptop, phone));
		service.recover(new BootstrapAdminService.RecoverManager(id, "new-password"));
		assertThat(account.getStatus()).isEqualTo(Account.ACTIVE_STATUS);
		assertThat(account.getFailedLoginAttempts()).isZero();
		assertThat(account.getPasswordHash()).isEqualTo("{bcrypt}encoded");
		assertThat(laptop.getRevokedAt()).isEqualTo(OffsetDateTime.now(clock));
		assertThat(phone.getRevokedAt()).isEqualTo(OffsetDateTime.now(clock));
		var order = inOrder(guard, accounts, families, audit);
		order.verify(guard).lock();
		order.verify(guard).lockManagerAccountsAndTargets(Set.of(id));
		order.verify(accounts).countActiveWithRole(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS);
		order.verify(accounts).findById(id);
		order.verify(accounts).findRoleCodes(id);
		order.verify(accounts).save(account);
		order.verify(families).findAllForRevocation(id);
		order.verify(families).save(laptop);
		order.verify(families).save(phone);
		order.verify(audit).record(null, id, AccountSecurityAudit.Action.RECOVER_BRANCH_MANAGER);
	}


	@Test
	void recoveryCannotGrantRolesOrRunWhileAnActiveManagerExists() {
		when(accounts.countActiveWithRole(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS)).thenReturn(1L);
		assertThatThrownBy(() -> service.recover(new BootstrapAdminService.RecoverManager(id, "new-password")))
				.isInstanceOf(BootstrapAdminDeniedException.class);
		when(accounts.countActiveWithRole(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS)).thenReturn(0L);
		when(accounts.findById(id)).thenReturn(java.util.Optional.of(new Account()));
		when(accounts.findRoleCodes(id)).thenReturn(Set.of(RoleCode.CUSTOMER));
		assertThatThrownBy(() -> service.recover(new BootstrapAdminService.RecoverManager(id, "new-password")))
				.isInstanceOf(BootstrapAdminDeniedException.class);
		verifyNoInteractions(passwords, audit, families);
		verify(accounts, never()).assignRole(any(), any());
	}


	@Test
	void inputsDoNotExposePasswordsInTheirStringRepresentation() {
		assertThat(new BootstrapAdminService.ProvisionManager("Manager", "0900000001", "secret-value").toString())
				.doesNotContain("secret-value", "0900000001");
		assertThat(new BootstrapAdminService.RecoverManager(id, "secret-value").toString())
				.doesNotContain("secret-value");
	}
}
