package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Service
@Profile({"api", "bootstrap-admin"})
public class AccountAdministrationGuard {
	@org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
	public boolean managerWasAssigned() {
		return Boolean.TRUE.equals(entities
				.createNativeQuery("select manager_ever_assigned from account_administration_guard where id = 1")
				.getSingleResult());
	}

	private final EntityManager entities;

	private final AccountRepository accounts;

	public AccountAdministrationGuard(EntityManager entities, AccountRepository accounts) {
		this.entities = entities;
		this.accounts = accounts;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void lock() {
		entities.createNativeQuery("select id from account_administration_guard where id = 1 for update")
				.getSingleResult();
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void lockManagerAccountsAndTargets(Set<UUID> accountIds) {
		Set<UUID> ordered = new TreeSet<>(Comparator.comparing(UUID::toString));
		ordered.addAll(accounts.findAccountIdsWithRole(RoleCode.BRANCH_MANAGER));
		ordered.addAll(accountIds);
		var locked = new ArrayList<Account>();
		for (UUID id : ordered) {
			accounts.findForUpdate(id).ifPresent(locked::add);
		}
		for (Account account : locked) {
			entities.refresh(account);
		}
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void requireManager(UUID actorId) {
		Account actor = accounts.findById(actorId).orElseThrow(AccountAdministrationDeniedException::new);
		if (!Account.ACTIVE_STATUS.equals(actor.getStatus())
				|| !accounts.findRoleCodes(actorId).contains(RoleCode.BRANCH_MANAGER)) {
			throw new AccountAdministrationDeniedException();
		}
	}
}
