package mastercookvn.mastercookvn.accounts;

import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.staffing.Staff;
import mastercookvn.mastercookvn.staffing.StaffRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class InternalAccountService {
	private final AccountRepository accounts;

	private final StaffRepository staff;

	private final PasswordEncoder passwords;

	private final AccountRoleChanges roles;

	public InternalAccountService(AccountRepository accounts, StaffRepository staff, PasswordEncoder passwords,
			AccountRoleChanges roles) {
		this.accounts = accounts;
		this.staff = staff;
		this.passwords = passwords;
		this.roles = roles;
	}


	public AccountView create(UUID actorId, CreateInternalAccount request) {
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
		return roles.created(actorId, account, internalRoles);
	}


	public AccountView update(UUID actorId, UUID accountId, UpdateAccount request) {
		Set<RoleCode> internalRoles = internalRoles(request.roles());
		String phone = AccountIdentityPolicy.normalizePhone(request.phone());
		Account account = accounts.findForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
		Set<RoleCode> currentRoles = accounts.findRoleCodes(accountId);
		validateRoles(account, currentRoles, internalRoles);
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
		return roles.updated(actorId, account, currentRoles, internalRoles);
	}


	private void validateRoles(Account account, Set<RoleCode> currentRoles, Set<RoleCode> internalRoles) {
		if (internalRoles.isEmpty() && !currentRoles.contains(RoleCode.CUSTOMER)) {
			throw new InternalRoleRequiredException();
		}
		if (currentRoles.contains(RoleCode.CUSTOMER) && account.getCustomer() == null) {
			throw new IllegalStateException("CUSTOMER requires a linked customer");
		}
	}


	private static Set<RoleCode> internalRoles(Set<Role> requested) {
		if (requested == null || requested.stream().anyMatch(java.util.Objects::isNull)
				|| requested.contains(Role.CUSTOMER)) {
			throw new InternalRoleRequiredException();
		}
		return requested.stream().map(role -> RoleCode.valueOf(role.name()))
				.collect(Collectors.toCollection(() -> java.util.EnumSet.noneOf(RoleCode.class)));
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
}
