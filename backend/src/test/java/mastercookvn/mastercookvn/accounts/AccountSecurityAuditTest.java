package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountSecurityAuditTest {
	@Test
	void eventContainsOnlyIdentityTimeAndActionWithoutCredentialsOrProfileData() {
		var entities = mock(EntityManager.class);
		var clock = Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC);
		var audit = new AccountSecurityAudit(entities, clock);
		UUID accountId = UUID.randomUUID();
		audit.record(accountId, accountId, AccountSecurityAudit.Action.REGISTER_CUSTOMER);
		var event = org.mockito.ArgumentCaptor.forClass(AccountSecurityEvent.class);
		verify(entities).persist(event.capture());
		assertThat(event.getValue().getActorId()).isEqualTo(accountId);
		assertThat(event.getValue().getSubjectId()).isEqualTo(accountId);
		assertThat(event.getValue().getOccurredAt()).isEqualTo(OffsetDateTime.now(clock));
		assertThat(event.getValue().getAction()).isEqualTo(AccountSecurityAudit.Action.REGISTER_CUSTOMER);
		assertThat(AccountSecurityEvent.class.getDeclaredFields()).extracting(java.lang.reflect.Field::getName)
				.containsExactlyInAnyOrder("actorId", "subjectId", "occurredAt", "action");
	}
}
