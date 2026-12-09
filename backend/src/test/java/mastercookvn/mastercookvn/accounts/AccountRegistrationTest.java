package mastercookvn.mastercookvn.accounts;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos.RegisterCustomer;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountRegistrationTest {
	private final AccountRepository accounts = mock(AccountRepository.class);

	private final CustomerRepository customers = mock(CustomerRepository.class);

	private final PasswordEncoder passwords = mock(PasswordEncoder.class);

	private final AccountSecurityAudit audit = mock(AccountSecurityAudit.class);

	private final UUID accountId = UUID.randomUUID();

	private final Customer customer = new Customer();

	private AccountRegistrationService registration;

	@BeforeEach
	void setUp() {
		registration = new AccountRegistrationService(accounts, customers, passwords, audit);
		customer.setName("Nguyễn An");
		customer.setPhone("0901234567");
		customer.setNotes("Private history");
		customer.setContactAddress("Existing address");
		when(customers.findForRegistration("0901234567")).thenReturn(Optional.of(customer));
		when(passwords.encode(" password ")).thenReturn("{bcrypt}encoded");
		when(accounts.saveAndFlush(any())).thenAnswer(invocation -> {
			Account saved = spy((Account) invocation.getArgument(0));
			doReturn(accountId).when(saved).getId();
			return saved;
		});
		when(accounts.assignRole(accountId, RoleCode.CUSTOMER.name())).thenReturn(1);
	}


	@Test
	void registrationPreservesExistingProfileAndGrantsOnlyCustomer() {
		UUID result = registration.register(new RegisterCustomer("  NGUYỄN   AN ", "+84 (901) 234-567", " password "));
		assertThat(result).isEqualTo(accountId);
		var captured = org.mockito.ArgumentCaptor.forClass(Account.class);
		verify(accounts).saveAndFlush(captured.capture());
		Account account = captured.getValue();
		assertThat(account.getPhone()).isEqualTo("0901234567");
		assertThat(account.getDisplayName()).isEqualTo(customer.getName());
		assertThat(account.getCustomer()).isSameAs(customer);
		assertThat(account.getStatus()).isEqualTo(Account.ACTIVE_STATUS);
		assertThat(account.getPasswordHash()).isEqualTo("{bcrypt}encoded");
		assertThat(account.getFailedLoginAttempts()).isZero();
		assertThat(customer.getNotes()).isEqualTo("Private history");
		assertThat(customer.getContactAddress()).isEqualTo("Existing address");
		verify(accounts).assignRole(accountId, RoleCode.CUSTOMER.name());
		verify(audit).record(accountId, accountId, AccountSecurityAudit.Action.REGISTER_CUSTOMER);
		verify(passwords).encode(" password ");
	}


	@Test
	void unicodeWhitespaceMatchesWithoutChangingExistingCustomerName() {
		for (String name : new String[]{"Nguyễn\u2003An", "\u00a0Nguyễn\u00a0An\u00a0"}) {
			assertThatCode(() -> registration.register(new RegisterCustomer(name, "0901234567", " password ")))
					.doesNotThrowAnyException();
		}
		customer.setName("Nguyễn\u2003An");
		assertThatCode(() -> registration.register(new RegisterCustomer("Nguyễn An", "0901234567", " password ")))
				.doesNotThrowAnyException();
		assertThat(customer.getName()).isEqualTo("Nguyễn\u2003An");
	}


	@Test
	void missingProfileUsesConflictSafeInsertBeforeLockedRead() {
		when(customers.findForRegistration("0901234567")).thenReturn(Optional.empty(), Optional.of(customer));
		registration.register(new RegisterCustomer("Nguyễn An", "0901234567", " password "));
		var order = inOrder(customers, accounts);
		order.verify(accounts).existsByPhone("0901234567");
		order.verify(customers).findForRegistration("0901234567");
		order.verify(customers).insertIfAbsent(any(UUID.class), eq("Nguyễn An"), eq("0901234567"));
		order.verify(customers).findForRegistration("0901234567");
		order.verify(accounts).saveAndFlush(any());
	}


	@Test
	void mismatchedNameReturnsSafeConflictWithoutChangingExistingProfile() {
		assertThatThrownBy(
				() -> registration.register(new RegisterCustomer("Someone else", "0901234567", " password ")))
				.isInstanceOf(CustomerProfileConflictException.class).hasMessageNotContaining(customer.getName())
				.hasMessageNotContaining(customer.getPhone());
		assertThat(customer.getName()).isEqualTo("Nguyễn An");
		verify(accounts, never()).saveAndFlush(any());
		verifyNoInteractions(passwords, audit);
	}


	@Test
	void accentDifferencesDoNotMatchAndDuplicateAccountsCannotBecomeCustomers() {
		assertThatThrownBy(() -> registration.register(new RegisterCustomer("Nguyen An", "0901234567", " password ")))
				.isInstanceOf(CustomerProfileConflictException.class);
		clearInvocations(customers);
		when(accounts.existsByPhone("0901234567")).thenReturn(true);
		assertThatThrownBy(() -> registration.register(new RegisterCustomer("Nguyễn An", "0901234567", " password ")))
				.isInstanceOf(AccountPhoneConflictException.class);
		verifyNoInteractions(customers, passwords, audit);
	}


	@Test
	void invalidPhoneAndNewPasswordFailBeforePersistence() {
		assertThatThrownBy(() -> registration.register(new RegisterCustomer("An", "bad", " password ")))
				.isInstanceOf(InvalidPhoneException.class);
		assertThatThrownBy(() -> registration.register(new RegisterCustomer("An", "0901234567", "short")))
				.isInstanceOf(PasswordPolicyViolationException.class);
		verifyNoInteractions(accounts, customers, passwords, audit);
	}


	@Test
	void onlyRecognizedAccountConstraintsBecomePublicConflicts() {
		for (String constraint : new String[]{"accounts_phone_key", "accounts_customer_id_key"}) {
			doThrow(new DataIntegrityViolationException("secret SQL",
					new ConstraintViolationException("secret SQL", new SQLException(), constraint))).when(accounts)
					.saveAndFlush(any());
			assertThatThrownBy(
					() -> registration.register(new RegisterCustomer("Nguyễn An", "0901234567", " password ")))
					.isInstanceOf(AccountPhoneConflictException.class).hasMessageNotContaining("secret");
		}
		var unknown = new DataIntegrityViolationException("unknown integrity failure");
		doThrow(unknown).when(accounts).saveAndFlush(any());
		assertThatThrownBy(() -> registration.register(new RegisterCustomer("Nguyễn An", "0901234567", " password ")))
				.isSameAs(unknown);
		verifyNoInteractions(audit);
	}


	@Test
	void missingSeededCustomerRoleFailsInsteadOfReturningRolelessAccount() {
		when(accounts.assignRole(accountId, RoleCode.CUSTOMER.name())).thenReturn(0);
		assertThatThrownBy(() -> registration.register(new RegisterCustomer("Nguyễn An", "0901234567", " password ")))
				.isInstanceOf(IllegalStateException.class);
		verifyNoInteractions(audit);
	}
}
