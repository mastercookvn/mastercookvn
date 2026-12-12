package mastercookvn.mastercookvn.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
public class AuthRateLimitService {
	public enum Operation {
		LOGIN, REGISTER, REFRESH, LOGOUT
	}

	private final AuthRateBuckets buckets;

	private final Clock clock;

	private final AuthRateLimitPolicy policy;

	private final SecretKeySpec key;

	public AuthRateLimitService(AuthRateBuckets buckets, Clock clock, AuthRateLimitPolicy policy) {
		this.buckets = buckets;
		this.clock = clock;
		this.policy = policy;
		this.key = new SecretKeySpec(Base64.getDecoder().decode(policy.secret()), "HmacSHA256");
	}


	@Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = AuthenticationRateLimitedException.class)
	public void consume(Operation operation, String peerAddress, String canonicalPhone) {
		int limit = switch (operation) {
			case LOGIN -> policy.loginIp();
			case REGISTER -> policy.registrationIp();
			case REFRESH -> policy.refreshIp();
			case LOGOUT -> policy.logoutIp();
		};
		increment(operation.name() + ":IP:" + peerAddress, limit);
		if (operation == Operation.LOGIN && canonicalPhone != null) {
			increment("LOGIN:PHONE:" + canonicalPhone, policy.loginPhone());
		}
	}


	@Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = AuthenticationRateLimitedException.class)
	public void consumeLoginPhone(String canonicalPhone) {
		increment("LOGIN:PHONE:" + canonicalPhone, policy.loginPhone());
	}


	private void increment(String identity, int limit) {
		Instant now = clock.instant();
		long start = Math.floorDiv(now.getEpochSecond(), policy.windowSeconds()) * policy.windowSeconds();
		OffsetDateTime window = Instant.ofEpochSecond(start).atOffset(ZoneOffset.UTC);
		String hash;
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(key);
			hash = HexFormat.of().formatHex(mac.doFinal(identity.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException failure) {
			throw new IllegalStateException("Authentication rate-limit hashing is unavailable.", failure);
		}
		if (buckets.increment(hash, window, limit) > limit) {
			long remainingMillis = Duration.between(now, window.plusSeconds(policy.windowSeconds()).toInstant())
					.toMillis();
			throw new AuthenticationRateLimitedException(Math.max(1, (remainingMillis + 999) / 1000));
		}
	}
}
