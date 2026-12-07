package mastercookvn.mastercookvn.security;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class JwtAccessTokens {
	public static final Duration LIFETIME = Duration.ofMinutes(15);

	private final JwtEncoder encoder;

	private final Clock clock;

	private final String issuer;

	private final String audience;

	public JwtAccessTokens(JwtEncoder encoder, Clock clock, @Value("${app.jwt.issuer}") String issuer,
			@Value("${app.jwt.audience}") String audience) {
		this.encoder = encoder;
		this.clock = clock;
		this.issuer = issuer;
		this.audience = audience;
	}


	public String issue(UUID accountId, UUID sessionId) {
		var now = clock.instant();
		var claims = JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience)).subject(accountId.toString())
				.id(UUID.randomUUID().toString()).issuedAt(now).notBefore(now).expiresAt(now.plus(LIFETIME))
				.claim("sid", sessionId.toString()).build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims))
				.getTokenValue();
	}
}
