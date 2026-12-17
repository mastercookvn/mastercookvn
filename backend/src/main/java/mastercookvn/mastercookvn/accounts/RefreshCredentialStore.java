package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("api")
public class RefreshCredentialStore {
	private final RefreshSessionRepository sessions;

	private final RefreshTokenRepository tokens;

	private final Clock clock;

	public RefreshCredentialStore(RefreshSessionRepository sessions, RefreshTokenRepository tokens, Clock clock) {
		this.sessions = sessions;
		this.tokens = tokens;
		this.clock = clock;
	}


	public Optional<UUID> findAccountId(String credential) {
		return tokens.findAccountId(hash(credential));
	}


	public Optional<StoredCredential> lock(String credential, UUID accountId) {
		String hash = hash(credential);
		var sessionId = tokens.findSessionId(hash);
		if (sessionId.isEmpty()) {
			return Optional.empty();
		}
		var session = sessions.findForRotation(sessionId.get());
		if (session.isEmpty()) {
			return Optional.empty();
		}
		var token = tokens.findByTokenHash(hash);
		if (token.isEmpty() || !session.get().getAccount().getId().equals(accountId)
				|| !token.get().getSession().getId().equals(sessionId.get())) {
			return Optional.empty();
		}
		return Optional.of(new StoredCredential(session.get(), token.get()));
	}


	public RefreshSession createFamily(Account account) {
		var session = new RefreshSession();
		session.setAccount(account);
		session.setExpiresAt(OffsetDateTime.now(clock).plus(TokenLifecycleService.REFRESH_LIFETIME));
		return sessions.save(session);
	}


	public void remember(RefreshSession session, String credential) {
		var token = new RefreshToken();
		token.setSession(session);
		token.setTokenHash(hash(credential));
		tokens.save(token);
	}


	public boolean usable(StoredCredential credential) {
		return credential.token().getConsumedAt() == null && active(credential.session());
	}


	public void consume(StoredCredential credential) {
		credential.token().setConsumedAt(OffsetDateTime.now(clock));
		tokens.save(credential.token());
	}


	public void revoke(RefreshSession session) {
		session.setRevokedAt(OffsetDateTime.now(clock));
		sessions.save(session);
	}


	public void revokeAll(UUID accountId) {
		for (RefreshSession session : sessions.findAllForRevocation(accountId)) {
			revoke(session);
		}
	}


	public void requireActiveFamily(UUID accountId, UUID sessionId) {
		var session = sessions.findById(sessionId).orElseThrow(() -> new BadCredentialsException("Invalid token"));
		if (!active(session) || !session.getAccount().getId().equals(accountId)) {
			throw new BadCredentialsException("Invalid token");
		}
	}


	private boolean active(RefreshSession session) {
		return session.getRevokedAt() == null && session.getExpiresAt().isAfter(OffsetDateTime.now(clock));
	}


	private static String hash(String token) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 unavailable", exception);
		}
	}

	public record StoredCredential(RefreshSession session, RefreshToken token) {
	}
}
