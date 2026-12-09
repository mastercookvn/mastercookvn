package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos.RegisterCustomer;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
public class AccountRegistrationService {
	private final AccountRepository accounts;

	private final CustomerRepository customers;

	private final PasswordEncoder passwords;

	private final AccountSecurityAudit audit;

	public AccountRegistrationService(AccountRepository accounts, CustomerRepository customers,
			PasswordEncoder passwords, AccountSecurityAudit audit) {
		this.accounts = accounts;
		this.customers = customers;
		this.passwords = passwords;
		this.audit = audit;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public UUID register(RegisterCustomer request) {
		String phone = AccountIdentityPolicy.normalizePhone(request.phone());
		AccountIdentityPolicy.validateNewPassword(request.password());
		if (accounts.existsByPhone(phone)) {
			throw new AccountPhoneConflictException();
		}
		String name = request.name().replaceAll("(?U)\\s+", " ").strip();
		Customer customer = customers.findForRegistration(phone).orElseGet(() -> {
			customers.insertIfAbsent(UUID.randomUUID(), name, phone);
			return customers.findForRegistration(phone)
					.orElseThrow(() -> new IllegalStateException("Customer insert did not produce a profile"));
		});
		if (!customer.getName().replaceAll("(?U)\\s+", " ").strip().equalsIgnoreCase(name)) {
			throw new CustomerProfileConflictException();
		}
		var account = new Account();
		account.setPhone(phone);
		account.setDisplayName(customer.getName());
		account.setPasswordHash(passwords.encode(request.password()));
		account.setStatus(Account.ACTIVE_STATUS);
		account.setCustomer(customer);
		try {
			account = accounts.saveAndFlush(account);
		} catch (DataIntegrityViolationException failure) {
			throw translateConflict(failure);
		}
		AccountRoleAssignments.assignCustomer(account, accounts);
		audit.record(account.getId(), account.getId(), AccountSecurityAudit.Action.REGISTER_CUSTOMER);
		return account.getId();
	}


	private RuntimeException translateConflict(DataIntegrityViolationException failure) {
		Throwable cause = failure;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation) {
				if ("accounts_phone_key".equals(violation.getConstraintName())
						|| "accounts_customer_id_key".equals(violation.getConstraintName())) {
					return new AccountPhoneConflictException();
				}
			}
			cause = cause.getCause();
		}
		return failure;
	}
}
