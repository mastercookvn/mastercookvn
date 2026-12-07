package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import mastercookvn.mastercookvn.security.JwtAccessTokens;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.accounts.AccountDtos.*;

@Service
@Profile("api")
public class TokenLifecycleService {
	public static final Duration REFRESH_LIFETIME = Duration.ofDays(30);

	private final RefreshSessionRepository sessions;

	private final RefreshTokenRepository tokens;

	private final AccountRepository accounts;

	private final JwtAccessTokens accessTokens;

	private final Clock clock;

	private final SecureRandom random = new SecureRandom();

	public TokenLifecycleService(RefreshSessionRepository sessions, RefreshTokenRepository tokens,
			AccountRepository accounts, JwtAccessTokens accessTokens, Clock clock) {
		this.sessions = sessions;
		this.tokens = tokens;
		this.accounts = accounts;
		this.accessTokens = accessTokens;
		this.clock = clock;
	}


	@Transactional
	public LoginTokens issue(UUID accountId) {
		AccountView account = currentAccount(accountId);
		var session = new RefreshSession();
		session.setAccount(accounts.findById(accountId).orElseThrow(InvalidCredentialsException::new));
		session.setExpiresAt(OffsetDateTime.now(clock).plus(REFRESH_LIFETIME));
		session = sessions.save(session);
		return rotate(session, account);
	}


	@Transactional(noRollbackFor = InvalidRefreshTokenException.class)
	public LoginTokens refresh(RefreshCredentials credentials) {
		String hash = hash(credentials.refreshToken());
		UUID sessionId = tokens.findSessionId(hash).orElseThrow(InvalidRefreshTokenException::new);
		RefreshSession session = sessions.findForRotation(sessionId).orElseThrow(InvalidRefreshTokenException::new);
		RefreshToken token = tokens.findByTokenHash(hash).orElseThrow(InvalidRefreshTokenException::new);
		if (token.getConsumedAt() != null || !active(session)) {
			session.setRevokedAt(OffsetDateTime.now(clock));
			sessions.save(session);
			throw new InvalidRefreshTokenException();
		}
		AccountView account;
		try {
			account = currentAccount(session.getAccount().getId());
		} catch (InvalidCredentialsException exception) {
			session.setRevokedAt(OffsetDateTime.now(clock));
			sessions.save(session);
			throw new InvalidRefreshTokenException();
		}
		token.setConsumedAt(OffsetDateTime.now(clock));
		tokens.save(token);
		return rotate(session, account);
	}


	@Transactional
	public void revoke(RefreshCredentials credentials) {
		var sessionId = tokens.findSessionId(hash(credentials.refreshToken()));
		if (sessionId.isEmpty()) {
			return;
		}
		sessions.findForRotation(sessionId.get()).ifPresent(session -> {
			session.setRevokedAt(OffsetDateTime.now(clock));
			sessions.save(session);
		});
	}


	@Transactional(readOnly = true)
	public AccountView authenticate(UUID accountId, UUID sessionId) {
		var session = sessions.findById(sessionId).orElseThrow(() -> new BadCredentialsException("Invalid token"));
		if (!active(session) || !session.getAccount().getId().equals(accountId)) {
			throw new BadCredentialsException("Invalid token");
		}
		try {
			return currentAccount(accountId);
		} catch (InvalidCredentialsException exception) {
			throw new BadCredentialsException("Invalid token", exception);
		}
	}


	private AccountView currentAccount(UUID id) {
		Account account = accounts.findById(id).orElseThrow(InvalidCredentialsException::new);
		if (!Account.ACTIVE_STATUS.equals(account.getStatus())) {
			throw new InvalidCredentialsException();
		}
		AccountView view = AccountViews.from(account, accounts.findRoleCodes(id));
		if (view.roles().isEmpty()) {
			throw new InvalidCredentialsException();
		}
		return view;
	}


	private boolean active(RefreshSession session) {
		return session.getRevokedAt() == null && session.getExpiresAt().isAfter(OffsetDateTime.now(clock));
	}


	private LoginTokens rotate(RefreshSession session, AccountView account) {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		var token = new RefreshToken();
		token.setSession(session);
		token.setTokenHash(hash(value));
		tokens.save(token);
		return new LoginTokens(accessTokens.issue(account.id(), session.getId()), TokenType.Bearer,
				JwtAccessTokens.LIFETIME.toSeconds(), value, account);
	}


	private String hash(String token) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 unavailable", exception);
		}
	}
}
