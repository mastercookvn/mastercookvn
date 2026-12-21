package mastercookvn.mastercookvn.settings;

import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Lazy
@Profile("!api-review")
public class SettingsActor {
	private final EntityManager entities;

	private final CurrentAccount current;

	private final mastercookvn.mastercookvn.booking.ResourceCapacityGuard guard;

	public SettingsActor(EntityManager entities, @Lazy CurrentAccount current,
			mastercookvn.mastercookvn.booking.ResourceCapacityGuard guard) {
		this.entities = entities;
		this.current = current;
		this.guard = guard;
	}


	public Account current() {
		return entities.getReference(Account.class, current.requireAccountId());
	}


	public void lockWrites() {
		guard.lock();
		entities.flush();
	}
}
