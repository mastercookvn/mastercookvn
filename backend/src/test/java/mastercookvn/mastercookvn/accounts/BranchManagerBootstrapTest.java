package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

class BranchManagerBootstrapTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final RoleRepository roles = mock(RoleRepository.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private final UUID accountId = UUID.randomUUID();

	private BranchManagerBootstrap bootstrap;

	@BeforeEach
	void setUp() {
		bootstrap = new BranchManagerBootstrap(accounts, roles, passwords, audit);
		when(roles.findByCodeForUpdate(RoleCode.BRANCH_MANAGER)).thenReturn(Optional.of(new Role()));
		when(passwords.encode("initial-password")).thenReturn("{bcrypt}encoded");
		when(accounts.saveAndFlush(any())).thenAnswer(invocation -> {
			Account saved = spy((Account) invocation.getArgument(0));
			doReturn(accountId).when(saved).getId();
			return saved;
		});
		when(accounts.assignRole(accountId, RoleCode.BRANCH_MANAGER.name())).thenReturn(1);
	}


	@Test
	void createsTheFirstBranchManagerWhenNoneExists() {
		boolean created = bootstrap.createIfAbsent("+84 900 000 001", "initial-password", " Quản   lý ");

		assertThat(created).isTrue();
		verify(accounts).assignRole(accountId, RoleCode.BRANCH_MANAGER.name());
		verify(audit).record(accountId, accountId, AccountSecurityAudit.Action.BOOTSTRAP_BRANCH_MANAGER);
	}


	@Test
	void doesNothingWhenAnActiveBranchManagerAlreadyExists() {
		when(accounts.countActiveWithRole(RoleCode.BRANCH_MANAGER, Account.ACTIVE_STATUS)).thenReturn(1L);

		assertThat(bootstrap.createIfAbsent("0900000001", "initial-password", "Quản lý")).isFalse();
		verify(accounts, never()).saveAndFlush(any());
	}


	@Test
	void refusesAPhoneThatAlreadyBelongsToAnotherAccount() {
		when(accounts.existsByPhone("0900000001")).thenReturn(true);

		assertThatThrownBy(() -> bootstrap.createIfAbsent("0900000001", "initial-password", "Quản lý"))
				.isInstanceOf(AccountPhoneConflictException.class);
	}


	@Test
	void runnerSkipsWhenNothingIsConfiguredAndFailsWhenOnlyOneValueIsGiven() {
		BranchManagerBootstrap unused = mock(BranchManagerBootstrap.class);
		new BranchManagerBootstrapRunner(unused, "", "", "Quản lý").run(new DefaultApplicationArguments());
		verify(unused, never()).createIfAbsent(any(), any(), any());

		assertThatThrownBy(() -> new BranchManagerBootstrapRunner(unused, "0900000001", "", "Quản lý")
				.run(new DefaultApplicationArguments())).isInstanceOf(IllegalStateException.class);
	}
}
