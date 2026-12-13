package mastercookvn.mastercookvn.accounts;

import java.time.OffsetDateTime;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Lazy
@Profile("api")
public class ExpiredAuthenticationCleanup {
	public static final int MAXIMUM_BATCH_SIZE = 500;

	private final RefreshSessionRepository sessions;

	private final RefreshTokenRepository tokens;

	private final AuthRateBuckets buckets;

	public ExpiredAuthenticationCleanup(RefreshSessionRepository sessions, RefreshTokenRepository tokens,
			AuthRateBuckets buckets) {
		this.sessions = sessions;
		this.tokens = tokens;
		this.buckets = buckets;
	}


	@Transactional
	public int deleteExpiredBatch(OffsetDateTime now, int batchSize) {
		if (batchSize < 1 || batchSize > MAXIMUM_BATCH_SIZE) {
			throw new IllegalArgumentException("Cleanup batch size must be between 1 and 500.");
		}
		var ids = sessions.findExpiredForCleanup(now, batchSize).stream()
				.filter(session -> !session.getExpiresAt().isAfter(now)).map(RefreshSession::getId).toList();
		if (ids.isEmpty()) {
			return 0;
		}
		tokens.deleteForFamilies(ids);
		int deleted = sessions.deleteExpiredFamilies(ids, now);
		if (deleted != ids.size()) {
			throw new IllegalStateException("Expired authentication cleanup changed an unexpected number of families.");
		}
		return deleted;
	}


	@Transactional
	public int deleteExpiredRateBuckets(OffsetDateTime olderThan) {
		return buckets.deleteExpiredBatch(olderThan, MAXIMUM_BATCH_SIZE);
	}
}
