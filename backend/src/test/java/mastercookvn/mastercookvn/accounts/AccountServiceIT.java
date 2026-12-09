package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import mastercookvn.mastercookvn.accounts.AccountDtos.AccountLock;
import mastercookvn.mastercookvn.accounts.AccountDtos.AccountView;
import mastercookvn.mastercookvn.accounts.AccountDtos.CreateInternalAccount;
import mastercookvn.mastercookvn.accounts.AccountDtos.ResetPassword;
import mastercookvn.mastercookvn.accounts.AccountDtos.SignIn;
import mastercookvn.mastercookvn.accounts.AccountDtos.UpdateAccount;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.AccountPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@ActiveProfiles({"integration-test", "api"})
@Transactional
class AccountServiceIT {
	private static final PageQuery DEFAULT_PAGE = new PageQuery(null, null, null);

	@Autowired
	private AccountService service;

	@Autowired
	private AccountLoginService login;

	@Autowired
	private BranchManagerBootstrap bootstrap;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID managerId;

	@BeforeEach
	void signInAsBranchManager() {
		managerId = UUID.randomUUID();
		jdbc.update(
				"insert into accounts(id, phone, password_hash, display_name, status) values (?, ?, 'x', 'IT manager', 'ACTIVE')",
				managerId, randomPhone());
		jdbc.update(
				"insert into account_roles(account_id, role_id) select ?, id from roles where code = 'BRANCH_MANAGER'",
				managerId);
		SecurityContextHolder.getContext().setAuthentication(
				new TestingAuthenticationToken(new AccountPrincipal(managerId), null, "ROLE_BRANCH_MANAGER"));
	}


	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void managesAnInternalAccountFromCreationToPasswordReset() {
		String phone = randomPhone();
		AccountView created = service.createAccount(
				new CreateInternalAccount("ITACC Kế Toán", phone, "temporary-pass", Set.of(Role.ACCOUNTANT), null));

		assertThat(created.roles()).containsExactly(Role.ACCOUNTANT);
		assertThat(login.authenticate(new SignIn(phone, "temporary-pass")).roles()).containsExactly(Role.ACCOUNTANT);
		assertThat(service.accounts("itacc", Role.ACCOUNTANT, false, DEFAULT_PAGE).items()).extracting(AccountView::id)
				.containsExactly(created.id());
		assertThat(service.accounts(phone, null, null, DEFAULT_PAGE).items()).hasSize(1);
		assertThat(service.accounts("itacc", Role.STOREKEEPER, null, DEFAULT_PAGE).items()).isEmpty();

		AccountView updated = service.updateAccount(created.id(),
				new UpdateAccount("ITACC Thủ Kho", phone, Set.of(Role.STOREKEEPER, Role.CONSULTANT), null));
		assertThat(updated.roles()).containsExactlyInAnyOrder(Role.STOREKEEPER, Role.CONSULTANT);
		assertThat(service.account(created.id()).roles()).containsExactlyInAnyOrder(Role.STOREKEEPER, Role.CONSULTANT);

		assertThat(service.lock(created.id(), new AccountLock(true)).locked()).isTrue();
		assertThatThrownBy(() -> login.authenticate(new SignIn(phone, "temporary-pass")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(service.accounts("itacc", null, true, DEFAULT_PAGE).items()).hasSize(1);
		assertThat(service.lock(created.id(), new AccountLock(false)).locked()).isFalse();

		service.reset(created.id(), new ResetPassword("another-temporary"));
		assertThatThrownBy(() -> login.authenticate(new SignIn(phone, "temporary-pass")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(login.authenticate(new SignIn(phone, "another-temporary")).id()).isEqualTo(created.id());
		assertThat(jdbc.queryForObject("select count(*) from account_security_events where subject_id = ?",
				Integer.class, created.id())).isEqualTo(5);
	}


	@Test
	void keepsTheCustomerRoleAndRefusesDuplicatePhones() {
		UUID customerId = UUID.randomUUID();
		String phone = randomPhone();
		jdbc.update("insert into customers(id, name, phone) values (?, 'ITACC Khách', ?)", customerId, phone);
		UUID accountId = UUID.randomUUID();
		jdbc.update(
				"insert into accounts(id, phone, password_hash, display_name, status, customer_id) values (?, ?, 'x', 'ITACC Khách', 'ACTIVE', ?)",
				accountId, phone, customerId);
		jdbc.update("insert into account_roles(account_id, role_id) select ?, id from roles where code = 'CUSTOMER'",
				accountId);

		assertThatThrownBy(() -> service.createAccount(
				new CreateInternalAccount("ITACC Trùng", phone, "temporary-pass", Set.of(Role.CONSULTANT), null)))
				.isInstanceOf(AccountPhoneConflictException.class);

		AccountView promoted = service.updateAccount(accountId,
				new UpdateAccount("ITACC Khách", phone, Set.of(Role.CONSULTANT), null));
		assertThat(promoted.roles()).containsExactlyInAnyOrder(Role.CUSTOMER, Role.CONSULTANT);
		assertThatThrownBy(() -> service.updateAccount(accountId,
				new UpdateAccount("ITACC Khách", randomPhone(), Set.of(Role.CONSULTANT), null)))
				.isInstanceOf(CustomerLinkedPhoneException.class);
	}


	@Test
	void protectsTheLastActiveBranchManager() {
		String otherPhone = randomPhone();
		AccountView other = service.createAccount(new CreateInternalAccount("ITACC Quản lý 2", otherPhone,
				"temporary-pass", Set.of(Role.BRANCH_MANAGER), null));
		jdbc.update(
				"update accounts set status = 'LOCKED' where id <> ? and id <> ? and status = 'ACTIVE' and id in (select account_id from account_roles where role_id in (select id from roles where code = 'BRANCH_MANAGER'))",
				managerId, other.id());

		service.updateAccount(other.id(),
				new UpdateAccount("ITACC Quản lý 2", otherPhone, Set.of(Role.CONSULTANT), null));
		assertThatThrownBy(() -> service.lock(managerId, new AccountLock(true)))
				.isInstanceOf(LastBranchManagerException.class);
		assertThatThrownBy(
				() -> service
						.updateAccount(managerId,
								new UpdateAccount("IT manager",
										jdbc.queryForObject("select phone from accounts where id = ?", String.class,
												managerId),
										Set.of(Role.CONSULTANT), null)))
				.isInstanceOf(LastBranchManagerException.class);
	}


	@Test
	void bootstrapDoesNothingWhileABranchManagerExists() {
		assertThat(bootstrap.createIfAbsent(randomPhone(), "initial-password", "Quản lý")).isFalse();
	}


	private static String randomPhone() {
		return "09%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000));
	}
}
