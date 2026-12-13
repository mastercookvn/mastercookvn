package mastercookvn.mastercookvn.accounts;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationCleanupTest {
	private final RefreshSessionRepository sessions = mock(RefreshSessionRepository.class);

	private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);

	private final AuthRateBuckets buckets = mock(AuthRateBuckets.class);

	private final ExpiredAuthenticationCleanup cleanup = new ExpiredAuthenticationCleanup(sessions, tokens, buckets);

	private final OffsetDateTime now = OffsetDateTime.parse("2026-12-13T12:00:00Z");

	@Test
	void preservesUnexpiredReplayEvidenceAndDeletesExpiredChildrenBeforeParents() {
		RefreshSession expired = family(now, false);
		RefreshSession expiredEarlier = family(now.minusNanos(1), true);
		RefreshSession revokedUnexpired = family(now.plusNanos(1), true);
		when(sessions.findExpiredForCleanup(now, 500)).thenReturn(List.of(expired, expiredEarlier, revokedUnexpired));
		List<UUID> ids = List.of(expired.getId(), expiredEarlier.getId());
		when(sessions.deleteExpiredFamilies(ids, now)).thenReturn(2);

		assertThat(cleanup.deleteExpiredBatch(now, 500)).isEqualTo(2);
		var order = inOrder(sessions, tokens);
		order.verify(sessions).findExpiredForCleanup(now, 500);
		order.verify(tokens).deleteForFamilies(ids);
		order.verify(sessions).deleteExpiredFamilies(ids, now);
		verifyNoInteractions(buckets);
	}


	@Test
	void emptyBatchesAndInvalidBoundsCannotDeleteAnything() {
		when(sessions.findExpiredForCleanup(now, 1)).thenReturn(List.of());
		assertThat(cleanup.deleteExpiredBatch(now, 1)).isZero();
		for (int size : new int[]{0, -1, 501}) {
			assertThatIllegalArgumentException().isThrownBy(() -> cleanup.deleteExpiredBatch(now, size));
		}
		verifyNoInteractions(tokens, buckets);
		verify(sessions, never()).deleteExpiredFamilies(anyList(), any());
	}


	@Test
	void databaseFailuresPropagateInsteadOfReportingSuccessfulDeletion() {
		RefreshSession expired = family(now, false);
		when(sessions.findExpiredForCleanup(now, 500)).thenReturn(List.of(expired));
		doThrow(new IllegalStateException("database unavailable")).when(tokens).deleteForFamilies(anyList());
		assertThatIllegalStateException().isThrownBy(() -> cleanup.deleteExpiredBatch(now, 500));
		verify(sessions, never()).deleteExpiredFamilies(anyList(), any());
	}


	@Test
	void rateDeletionUsesItsCutoffAndBoundedStoreOperationOnly() {
		OffsetDateTime cutoff = now.minusHours(24);
		when(buckets.deleteExpiredBatch(cutoff, 500)).thenReturn(7);
		assertThat(cleanup.deleteExpiredRateBuckets(cutoff)).isEqualTo(7);
		verify(buckets).deleteExpiredBatch(cutoff, 500);
		verifyNoInteractions(sessions, tokens);
	}


	private RefreshSession family(OffsetDateTime expiry, boolean revoked) {
		RefreshSession family = spy(new RefreshSession());
		doReturn(UUID.randomUUID()).when(family).getId();
		family.setExpiresAt(expiry);
		if (revoked) {
			family.setRevokedAt(now.minusHours(1));
		}
		return family;
	}
}
