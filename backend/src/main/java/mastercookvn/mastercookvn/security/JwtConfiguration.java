package mastercookvn.mastercookvn.security;

import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@Configuration
@Profile("api")
public class JwtConfiguration {
	private final SecretKey key;

	private final String issuer;

	private final String audience;

	private final Clock clock;

	public JwtConfiguration(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.issuer}") String issuer,
			@Value("${app.jwt.audience}") String audience, Clock clock) {
		byte[] bytes = Base64.getDecoder().decode(secret);
		if (bytes.length < 32 || issuer.isBlank() || audience.isBlank()) {
			throw new IllegalArgumentException(
					"JWT requires a base64-encoded key of at least 32 bytes, issuer and audience");
		}
		this.key = new SecretKeySpec(bytes, "HmacSHA256");
		this.issuer = issuer;
		this.audience = audience;
		this.clock = clock;
	}


	@Bean
	JwtEncoder jwtEncoder() {
		return NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
	}


	@Bean
	JwtDecoder jwtDecoder() {
		var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
		var timestamps = new JwtTimestampValidator(Duration.ZERO);
		timestamps.setClock(clock);
		timestamps.setAllowEmptyExpiryClaim(false);
		timestamps.setAllowEmptyNotBeforeClaim(false);
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestamps, new JwtIssuerValidator(issuer),
				new JwtClaimValidator<List<String>>("aud", values -> values != null && values.contains(audience))));
		return decoder;
	}
}
