package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.EntityManager;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationCleanupContractTest {
	@Test
	void rateDeletionKeepsTheCutoffStrictAndBoundsLockedRows() {
		EntityManager entities = mock(EntityManager.class);
		jakarta.persistence.Query statement = mock(jakarta.persistence.Query.class);
		when(entities.createNativeQuery(anyString())).thenReturn(statement);
		when(statement.setParameter(anyString(), any())).thenReturn(statement);
		when(statement.executeUpdate()).thenReturn(3);
		OffsetDateTime cutoff = OffsetDateTime.parse("2026-12-12T12:00:00Z");
		assertThat(new AuthRateBuckets(entities).deleteExpiredBatch(cutoff, 500)).isEqualTo(3);
		var sql = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(entities).createNativeQuery(sql.capture());
		assertThat(sql.getValue()).contains("window_start < :olderThan", "limit :batchSize", "for update skip locked",
				"delete from authentication_rate_buckets");
		verify(statement).setParameter("olderThan", cutoff);
		verify(statement).setParameter("batchSize", 500);
	}


	@Test
	void familySelectionBoundsCandidatesThenLocksInCanonicalIdOrderWithoutRevocationFiltering() throws Exception {
		Query query = RefreshSessionRepository.class.getMethod("findExpiredForCleanup", OffsetDateTime.class, int.class)
				.getAnnotation(Query.class);
		assertThat(query.nativeQuery()).isTrue();
		assertThat(query.value()).contains("expires_at <= :now", "limit :batchSize", "order by s.id",
				"for update of s skip locked");
		assertThat(query.value()).doesNotContain("revoked_at", "accounts");
		assertThat(RefreshTokenRepository.class.getMethod("deleteForFamilies", List.class).getAnnotation(Query.class)
				.value()).contains("t.session.id in :ids");
		assertThat(RefreshSessionRepository.class.getMethod("deleteExpiredFamilies", List.class, OffsetDateTime.class)
				.getAnnotation(Query.class).value()).contains("s.expiresAt <= :now");
	}


	@Test
	void schedulingIsHourlyApiOnlyAndBatchMethodsDeclareTransactions() throws Exception {
		Scheduled schedule = AuthenticationCleanupJob.class.getMethod("run").getAnnotation(Scheduled.class);
		assertThat(schedule.fixedDelay()).isEqualTo(1);
		assertThat(schedule.initialDelay()).isEqualTo(1);
		assertThat(schedule.timeUnit()).isEqualTo(TimeUnit.HOURS);
		for (Class<?> type : List.of(AuthenticationCleanupJob.class, AuthenticationCleanupConfiguration.class,
				ExpiredAuthenticationCleanup.class)) {
			assertThat(type.getAnnotation(Profile.class).value()).containsExactly("api");
		}
		assertThat(ExpiredAuthenticationCleanup.class.getMethod("deleteExpiredBatch", OffsetDateTime.class, int.class)
				.getAnnotation(Transactional.class)).isNotNull();
		assertThat(ExpiredAuthenticationCleanup.class.getMethod("deleteExpiredRateBuckets", OffsetDateTime.class)
				.getAnnotation(Transactional.class)).isNotNull();
		assertThat(AuthenticationCleanupJob.class.getMethod("run").getAnnotation(Transactional.class)).isNull();
	}
}
