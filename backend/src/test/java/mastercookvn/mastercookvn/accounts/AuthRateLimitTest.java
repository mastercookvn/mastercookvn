package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

class AuthRateLimitTest {
	private final AuthRateBuckets buckets = mock(AuthRateBuckets.class);

	private final Map<String, Long> counts = new HashMap<>();

	private final Instant now = Instant.parse("2026-12-12T12:00:01.100Z");

	private AuthRateLimitService service;

	@BeforeEach
	void setUp() {
		when(buckets.increment(anyString(), any(), anyLong()))
				.thenAnswer(call -> counts.merge(call.getArgument(0) + ":" + call.getArgument(1), 1L, Long::sum));
		service = new AuthRateLimitService(buckets, Clock.fixed(now, ZoneOffset.UTC), policy());
	}


	@Test
	void enforcesEveryApprovedIpBudgetAndLoginPhoneBudget() {
		for (var operation : AuthRateLimitService.Operation.values()) {
			int limit = switch (operation) {
				case LOGIN -> 30;
				case REGISTER -> 5;
				case REFRESH, LOGOUT -> 60;
			};
			for (int i = 0; i < limit; i++) {
				service.consume(operation, "192.0.2.10", null);
			}
			assertThatThrownBy(() -> service.consume(operation, "192.0.2.10", null))
					.isInstanceOf(AuthenticationRateLimitedException.class);
		}
		for (int i = 0; i < 10; i++) {
			service.consumeLoginPhone("0901234567");
		}
		assertThatThrownBy(() -> service.consumeLoginPhone("0901234567"))
				.isInstanceOf(AuthenticationRateLimitedException.class);
	}


	@Test
	void blockedIpCannotAllocatePhoneBucketsAndStoredKeysContainNoIdentifiers() {
		for (int i = 0; i < 30; i++) {
			service.consume(AuthRateLimitService.Operation.LOGIN, "192.0.2.10", null);
		}
		assertThatThrownBy(() -> service.consume(AuthRateLimitService.Operation.LOGIN, "192.0.2.10", "0901234567"))
				.isInstanceOf(AuthenticationRateLimitedException.class);
		var keys = ArgumentCaptor.forClass(String.class);
		verify(buckets, times(31)).increment(keys.capture(), any(), eq(30L));
		assertThat(keys.getAllValues())
				.allSatisfy(key -> assertThat(key).matches("[0-9a-f]{64}").doesNotContain("192.0.2.10", "0901234567"));
	}


	@Test
	void windowsResetAtTheBoundaryAndRetryAfterRoundsUp() {
		for (int i = 0; i < 5; i++) {
			service.consume(AuthRateLimitService.Operation.REGISTER, "192.0.2.10", null);
		}
		assertThatThrownBy(() -> service.consume(AuthRateLimitService.Operation.REGISTER, "192.0.2.10", null))
				.isInstanceOfSatisfying(AuthenticationRateLimitedException.class,
						failure -> assertThat(failure.retryAfterSeconds()).isEqualTo(59));
		var next = new AuthRateLimitService(buckets, Clock.fixed(Instant.parse("2026-12-12T12:01:00Z"), ZoneOffset.UTC),
				policy());
		assertThatCode(() -> next.consume(AuthRateLimitService.Operation.REGISTER, "192.0.2.10", null))
				.doesNotThrowAnyException();
	}


	@Test
	void separateServiceInstancesShareTheStoreAndInfrastructureFailuresAreNotRateLimits() {
		var other = new AuthRateLimitService(buckets, Clock.fixed(now, ZoneOffset.UTC), policy());
		for (int i = 0; i < 5; i++) {
			(i % 2 == 0 ? service : other).consume(AuthRateLimitService.Operation.REGISTER, "192.0.2.10", null);
		}
		assertThatThrownBy(() -> other.consume(AuthRateLimitService.Operation.REGISTER, "192.0.2.10", null))
				.isInstanceOf(AuthenticationRateLimitedException.class);
		doThrow(new IllegalStateException("database unavailable")).when(buckets).increment(anyString(), any(),
				anyLong());
		assertThatThrownBy(() -> service.consume(AuthRateLimitService.Operation.REFRESH, "192.0.2.10", null))
				.isInstanceOf(IllegalStateException.class);
	}


	@Test
	void expectedQuotaFailuresCommitTheirIndependentTransaction() throws Exception {
		for (var method : AuthRateLimitService.class.getDeclaredMethods()) {
			if (method.getName().equals("consume") || method.getName().equals("consumeLoginPhone")) {
				var transaction = method.getAnnotation(Transactional.class);
				assertThat(transaction.propagation()).isEqualTo(Propagation.REQUIRES_NEW);
				assertThat(transaction.noRollbackFor()).contains(AuthenticationRateLimitedException.class);
			}
		}
	}


	static AuthRateLimitPolicy policy() {
		return AuthRateLimitPolicy.builder().secret(Base64.getEncoder().encodeToString(new byte[32])).windowSeconds(60)
				.loginIp(30).loginPhone(10).registrationIp(5).refreshIp(60).logoutIp(60).build();
	}


	@Test
	void configurationRequiresAnIndependentSecretAndNeverPrintsIt() {
		var policy = policy();
		assertThat(policy.toString()).doesNotContain(policy.secret());
		assertThatThrownBy(() -> AuthRateLimitPolicy.builder().secret("").build())
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> AuthRateLimitPolicy.builder().secret("short").build())
				.isInstanceOf(IllegalArgumentException.class);
	}
}
