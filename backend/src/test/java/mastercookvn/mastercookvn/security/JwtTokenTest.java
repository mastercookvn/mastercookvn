package mastercookvn.mastercookvn.security;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import static org.assertj.core.api.Assertions.*;

class JwtTokenTest {
	private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

	private static final String SECRET = Base64.getEncoder().encodeToString(new byte[32]);

	@Test
	void signedTokenHasBoundedLifetimeAndNoPersonalData() {
		var configuration = configuration(SECRET, NOW);
		var tokens = new JwtAccessTokens(configuration.jwtEncoder(), Clock.fixed(NOW, ZoneOffset.UTC), "mastercookvn",
				"mastercookvn-api");
		UUID account = UUID.randomUUID();
		UUID session = UUID.randomUUID();
		var jwt = configuration.jwtDecoder().decode(tokens.issue(account, session));
		assertThat(jwt.getSubject()).isEqualTo(account.toString());
		assertThat(jwt.getClaimAsString("sid")).isEqualTo(session.toString());
		assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plusSeconds(900));
		assertThat(jwt.getClaims()).doesNotContainKeys("roles", "password", "phone", "passwordHash");
	}


	@Test
	void expiredAndIncorrectlySignedTokensAreRejected() {
		var configuration = configuration(SECRET, NOW);
		var tokens = new JwtAccessTokens(configuration.jwtEncoder(), Clock.fixed(NOW, ZoneOffset.UTC), "mastercookvn",
				"mastercookvn-api");
		String token = tokens.issue(UUID.randomUUID(), UUID.randomUUID());
		assertThatThrownBy(() -> configuration(SECRET, NOW.plusSeconds(901)).jwtDecoder().decode(token))
				.isInstanceOf(JwtException.class);
		byte[] anotherKey = new byte[32];
		anotherKey[0] = 1;
		assertThatThrownBy(
				() -> configuration(Base64.getEncoder().encodeToString(anotherKey), NOW).jwtDecoder().decode(token))
				.isInstanceOf(JwtException.class);
	}


	@Test
	void signingKeyMustBeProvisionedAndStrongEnough() {
		assertThatThrownBy(() -> configuration("", NOW)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> configuration(Base64.getEncoder().encodeToString(new byte[16]), NOW))
				.isInstanceOf(IllegalArgumentException.class);
	}


	@Test
	void issuerAudienceRequiredTimesAndPayloadIntegrityAreValidated() {
		var configuration = configuration(SECRET, NOW);
		var tokens = new JwtAccessTokens(configuration.jwtEncoder(), Clock.fixed(NOW, ZoneOffset.UTC), "mastercookvn",
				"mastercookvn-api");
		String value = tokens.issue(UUID.randomUUID(), UUID.randomUUID());
		var original = configuration.jwtDecoder().decode(value);
		for (String required : java.util.List.of("iss", "aud", "exp", "nbf")) {
			var claims = JwtClaimsSet.builder().claims(values -> {
				values.putAll(original.getClaims());
				values.remove(required);
			}).build();
			String invalid = configuration.jwtEncoder()
					.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
					.getTokenValue();
			assertThatThrownBy(() -> configuration.jwtDecoder().decode(invalid)).as("missing %s", required)
					.isInstanceOf(JwtException.class);
		}
		assertThatThrownBy(() -> new JwtConfiguration(SECRET, "different-issuer", "mastercookvn-api",
				Clock.fixed(NOW, ZoneOffset.UTC)).jwtDecoder().decode(value)).isInstanceOf(JwtException.class);
		assertThatThrownBy(() -> new JwtConfiguration(SECRET, "mastercookvn", "different-audience",
				Clock.fixed(NOW, ZoneOffset.UTC)).jwtDecoder().decode(value)).isInstanceOf(JwtException.class);
		String[] parts = value.split("\\.");
		String payload = new String(Base64.getUrlDecoder().decode(parts[1]), java.nio.charset.StandardCharsets.UTF_8)
				.replace(original.getSubject(), UUID.randomUUID().toString());
		String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding()
				.encodeToString(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8)) + "." + parts[2];
		assertThatThrownBy(() -> configuration.jwtDecoder().decode(tampered)).isInstanceOf(JwtException.class);
	}


	private JwtConfiguration configuration(String secret, Instant time) {
		return new JwtConfiguration(secret, "mastercookvn", "mastercookvn-api", Clock.fixed(time, ZoneOffset.UTC));
	}
}
