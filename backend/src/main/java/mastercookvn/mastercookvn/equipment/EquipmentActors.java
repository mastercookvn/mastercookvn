package mastercookvn.mastercookvn.equipment;

import java.time.Clock;
import java.time.OffsetDateTime;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.booking.ResourceCapacityGuard;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class EquipmentActors {
	private final CurrentAccount currentAccount;

	private final EntityManager entityManager;

	private final ObjectProvider<Clock> clock;

	private final ResourceCapacityGuard capacity;

	public EquipmentActors(CurrentAccount currentAccount, EntityManager entityManager, ObjectProvider<Clock> clock,
			ResourceCapacityGuard capacity) {
		this.currentAccount = currentAccount;
		this.entityManager = entityManager;
		this.clock = clock;
		this.capacity = capacity;
	}


	void lockCapacity() {
		capacity.lock();
	}


	Account current() {
		return entityManager.getReference(Account.class, currentAccount.requireAccountId());
	}


	OffsetDateTime now() {
		return OffsetDateTime.now(clock.getIfAvailable(Clock::systemUTC));
	}
}
