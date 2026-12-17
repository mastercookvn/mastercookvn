package mastercookvn.mastercookvn.accounts;

import java.util.Set;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class AccountAdministration {
	private final AccountAdministrationGuard guard;

	private final CurrentAccount actor;

	public AccountAdministration(AccountAdministrationGuard guard, CurrentAccount actor) {
		this.guard = guard;
		this.actor = actor;
	}


	public UUID begin(UUID targetId) {
		UUID actorId = actor.requireAccountId();
		guard.lock();
		guard.lockManagerAccountsAndTargets(
				targetId == null || actorId.equals(targetId) ? Set.of(actorId) : Set.of(actorId, targetId));
		guard.requireManager(actorId);
		return actorId;
	}
}
