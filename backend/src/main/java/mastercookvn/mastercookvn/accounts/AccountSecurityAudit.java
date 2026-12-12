package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile({"api", "bootstrap-admin"})
public class AccountSecurityAudit {
	public enum Action {
		REGISTER_CUSTOMER, BOOTSTRAP_BRANCH_MANAGER, CREATE_INTERNAL_ACCOUNT, UPDATE_ACCOUNT, LOCK_ACCOUNT, UNLOCK_ACCOUNT, RESET_PASSWORD, CHANGE_PASSWORD, RECOVER_BRANCH_MANAGER
	}

	private final EntityManager entities;

	private final Clock clock;

	public AccountSecurityAudit(EntityManager entities, Clock clock) {
		this.entities = entities;
		this.clock = clock;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void record(UUID actorId, UUID subjectId, Action action) {
		var event = new AccountSecurityEvent();
		event.setOccurredAt(OffsetDateTime.now(clock));
		event.setActorId(actorId);
		event.setSubjectId(subjectId);
		event.setAction(action);
		entities.persist(event);
	}
}
