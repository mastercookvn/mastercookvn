package mastercookvn.mastercookvn.accounts;

import java.util.Base64;
import lombok.Builder;

@Builder
public record AuthRateLimitPolicy(String secret, int windowSeconds, int loginIp, int loginPhone, int registrationIp,
		int refreshIp, int logoutIp) {
	public AuthRateLimitPolicy {
		if (secret == null || secret.isBlank() || Base64.getDecoder().decode(secret).length < 32) {
			throw new IllegalArgumentException("AUTH_RATE_LIMIT_SECRET must contain at least 32 Base64-encoded bytes.");
		}
		if (windowSeconds < 1 || loginIp < 1 || loginPhone < 1 || registrationIp < 1 || refreshIp < 1 || logoutIp < 1) {
			throw new IllegalArgumentException("Authentication rate limits must be positive.");
		}
	}


	@Override
	public String toString() {
		return "AuthRateLimitPolicy[secret=<redacted>]";
	}
}
