package mastercookvn.mastercookvn.inventory;

import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * The signed-in account recorded as entering, counting, closing or deciding an
 * inventory record.
 */
@Component
@Profile("!api-review")
public class InventoryActors {
	private final CurrentAccount currentAccount;

	private final EntityManager entityManager;

	// Lazy: contexts without a database or a signed-in account source still start.
	@Lazy
	public InventoryActors(CurrentAccount currentAccount, EntityManager entityManager) {
		this.currentAccount = currentAccount;
		this.entityManager = entityManager;
	}


	Account current() {
		return entityManager.getReference(Account.class, currentAccount.requireAccountId());
	}
}
