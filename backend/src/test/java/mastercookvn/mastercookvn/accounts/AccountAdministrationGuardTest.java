package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class AccountAdministrationGuardTest {
	private final EntityManager entities = mock(EntityManager.class);

	private final AccountRepository accounts = mock(AccountRepository.class);

	private final AccountAdministrationGuard guard = new AccountAdministrationGuard(entities, accounts);

	@Test
	void locksAllManagersAndTargetsInDatabaseUuidOrderBeforeRefreshingAnyStatus() {
		UUID first = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID middle = UUID.fromString("70000000-0000-0000-0000-000000000001");
		UUID last = UUID.fromString("f0000000-0000-0000-0000-000000000001");
		Account firstAccount = new Account();
		Account middleAccount = new Account();
		Account lastAccount = new Account();
		when(accounts.findAccountIdsWithRole(RoleCode.BRANCH_MANAGER)).thenReturn(List.of(last, first));
		when(accounts.findForUpdate(first)).thenReturn(Optional.of(firstAccount));
		when(accounts.findForUpdate(middle)).thenReturn(Optional.of(middleAccount));
		when(accounts.findForUpdate(last)).thenReturn(Optional.of(lastAccount));
		Query query = mock(Query.class);
		when(entities.createNativeQuery(anyString())).thenReturn(query);

		guard.lock();
		guard.lockManagerAccountsAndTargets(Set.of(middle, last));

		InOrder order = inOrder(entities, query, accounts);
		order.verify(entities).createNativeQuery("select id from account_administration_guard where id = 1 for update");
		order.verify(query).getSingleResult();
		order.verify(accounts).findAccountIdsWithRole(RoleCode.BRANCH_MANAGER);
		order.verify(accounts).findForUpdate(first);
		order.verify(accounts).findForUpdate(middle);
		order.verify(accounts).findForUpdate(last);
		order.verify(entities).refresh(firstAccount);
		order.verify(entities).refresh(middleAccount);
		order.verify(entities).refresh(lastAccount);
	}


	@Test
	void rejectsAnActorLockedWhileWaitingAndAnActorWithRemovedManagerRole() {
		UUID id = UUID.randomUUID();
		Account actor = new Account();
		actor.setStatus(Account.LOCKED_STATUS);
		when(accounts.findById(id)).thenReturn(Optional.of(actor));
		when(accounts.findRoleCodes(id)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));
		assertThatThrownBy(() -> guard.requireManager(id)).isInstanceOf(AccountAdministrationDeniedException.class);
		actor.setStatus(Account.ACTIVE_STATUS);
		when(accounts.findRoleCodes(id)).thenReturn(Set.of(RoleCode.CONSULTANT));
		assertThatThrownBy(() -> guard.requireManager(id)).isInstanceOf(AccountAdministrationDeniedException.class);
		when(accounts.findRoleCodes(id)).thenReturn(Set.of(RoleCode.BRANCH_MANAGER));
		assertThatCode(() -> guard.requireManager(id)).doesNotThrowAnyException();
	}
}
