package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class AuthenticationCleanupJob {
	private static final Logger LOG = LoggerFactory.getLogger(AuthenticationCleanupJob.class);

	private static final int MAXIMUM_BATCHES_PER_RUN = 10;

	private final ExpiredAuthenticationCleanup cleanup;

	private final Clock clock;

	private final AuthRateLimitPolicy policy;

	public AuthenticationCleanupJob(ExpiredAuthenticationCleanup cleanup, Clock clock, AuthRateLimitPolicy policy) {
		this.cleanup = cleanup;
		this.clock = clock;
		this.policy = policy;
	}


	@Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	public void run() {
		OffsetDateTime now = OffsetDateTime.now(clock);
		int families = 0;
		int rateBuckets = 0;
		try {
			for (int batch = 0; batch < MAXIMUM_BATCHES_PER_RUN; batch++) {
				int deleted = cleanup.deleteExpiredBatch(now, ExpiredAuthenticationCleanup.MAXIMUM_BATCH_SIZE);
				families += deleted;
				if (deleted < ExpiredAuthenticationCleanup.MAXIMUM_BATCH_SIZE) {
					break;
				}
			}
			OffsetDateTime cutoff = now.minusHours(24).minusSeconds(policy.windowSeconds());
			for (int batch = 0; batch < MAXIMUM_BATCHES_PER_RUN; batch++) {
				int deleted = cleanup.deleteExpiredRateBuckets(cutoff);
				rateBuckets += deleted;
				if (deleted < ExpiredAuthenticationCleanup.MAXIMUM_BATCH_SIZE) {
					break;
				}
			}
			LOG.info("Authentication cleanup removed {} expired families and {} old rate buckets.", families,
					rateBuckets);
		} catch (RuntimeException failure) {
			LOG.error(
					"Authentication cleanup failed after removing {} families and {} rate buckets; retry on the next run.",
					families, rateBuckets, failure);
		}
	}
}
