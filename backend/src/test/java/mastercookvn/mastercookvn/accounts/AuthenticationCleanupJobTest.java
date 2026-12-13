package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationCleanupJobTest {
	private final ExpiredAuthenticationCleanup cleanup = mock(ExpiredAuthenticationCleanup.class);

	private final Clock clock = Clock.fixed(Instant.parse("2026-12-13T12:00:00Z"), ZoneOffset.UTC);

	private final AuthRateLimitPolicy policy = AuthRateLimitPolicy.builder()
			.secret(Base64.getEncoder().encodeToString(new byte[32])).windowSeconds(60).loginIp(30).loginPhone(10)
			.registrationIp(5).refreshIp(60).logoutIp(60).build();

	@Test
	void limitsEachRunAndKeepsRateWindowsForTwentyFourHoursAfterTheirEnd() {
		OffsetDateTime now = OffsetDateTime.now(clock);
		when(cleanup.deleteExpiredBatch(now, 500)).thenReturn(500);
		when(cleanup.deleteExpiredRateBuckets(now.minusHours(24).minusSeconds(60))).thenReturn(500);
		new AuthenticationCleanupJob(cleanup, clock, policy).run();
		verify(cleanup, times(10)).deleteExpiredBatch(now, 500);
		verify(cleanup, times(10)).deleteExpiredRateBuckets(now.minusHours(24).minusSeconds(60));
	}


	@Test
	void stopsOnPartialBatchAndLogsFailureWithoutContinuingTheRun() {
		when(cleanup.deleteExpiredBatch(any(), eq(500))).thenReturn(1);
		when(cleanup.deleteExpiredRateBuckets(any())).thenReturn(0);
		new AuthenticationCleanupJob(cleanup, clock, policy).run();
		verify(cleanup).deleteExpiredBatch(any(), eq(500));
		verify(cleanup).deleteExpiredRateBuckets(any());

		reset(cleanup);
		when(cleanup.deleteExpiredBatch(any(), eq(500))).thenThrow(new IllegalStateException("unavailable"));
		assertThatCode(() -> new AuthenticationCleanupJob(cleanup, clock, policy).run()).doesNotThrowAnyException();
		verify(cleanup, never()).deleteExpiredRateBuckets(any());
	}
}
