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
import org.springframework.transaction.annotation.Propagation;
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
        Account locked = accounts.findForUpdate(accountId).orElseThrow(InvalidCredentialsException::new);
        AccountView account = currentAccount(locked);
        var session = new RefreshSession();
        session.setAccount(locked);
        session.setExpiresAt(OffsetDateTime.now(clock).plus(REFRESH_LIFETIME));
        session = sessions.save(session);
        return issueTokenPair(session, account);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public LoginTokens refresh(RefreshCredentials credentials) {
        String hash = hash(credentials.refreshToken());
        UUID accountId = tokens.findAccountId(hash).orElseThrow(InvalidRefreshTokenException::new);
        Account locked = accounts.findForUpdate(accountId).orElseThrow(InvalidRefreshTokenException::new);
        UUID sessionId = tokens.findSessionId(hash).orElseThrow(InvalidRefreshTokenException::new);
        RefreshSession session = sessions.findForRotation(sessionId).orElseThrow(InvalidRefreshTokenException::new);
        RefreshToken token = tokens.findByTokenHash(hash).orElseThrow(InvalidRefreshTokenException::new);
        if (!session.getAccount().getId().equals(accountId) || !token.getSession().getId().equals(sessionId)) {
            throw new InvalidRefreshTokenException();
        }
        if (token.getConsumedAt() != null || !active(session)) {
            session.setRevokedAt(OffsetDateTime.now(clock));
            sessions.save(session);
            throw new InvalidRefreshTokenException();
        }
        AccountView account;
        try {
            account = currentAccount(locked);
        } catch (InvalidCredentialsException exception) {
            session.setRevokedAt(OffsetDateTime.now(clock));
            sessions.save(session);
            throw new InvalidRefreshTokenException();
        }
        token.setConsumedAt(OffsetDateTime.now(clock));
        tokens.save(token);
        return issueTokenPair(session, account);
    }

    @Transactional
    public void revoke(RefreshCredentials credentials) {
        String hash = hash(credentials.refreshToken());
        var accountId = tokens.findAccountId(hash);
        if (accountId.isEmpty() || accounts.findForUpdate(accountId.get()).isEmpty()) {
            return;
        }
        var sessionId = tokens.findSessionId(hash);
        if (sessionId.isEmpty()) {
            return;
        }
        var session = sessions.findForRotation(sessionId.get());
        if (session.isEmpty()) {
            return;
        }
        var token = tokens.findByTokenHash(hash);
        if (token.isEmpty() || !session.get().getAccount().getId().equals(accountId.get())
                || !token.get().getSession().getId().equals(sessionId.get())) {
            return;
        }
        session.get().setRevokedAt(OffsetDateTime.now(clock));
        sessions.save(session.get());
    }

    @Transactional(readOnly = true)
    public AccountView authenticate(UUID accountId, UUID sessionId) {
        var session = sessions.findById(sessionId).orElseThrow(() -> new BadCredentialsException("Invalid token"));
        if (!active(session) || !session.getAccount().getId().equals(accountId)) {
            throw new BadCredentialsException("Invalid token");
        }
        try {
            return currentAccount(accounts.findById(accountId).orElseThrow(InvalidCredentialsException::new));
        } catch (InvalidCredentialsException exception) {
            throw new BadCredentialsException("Invalid token", exception);
        }
    }

    /**
     * The caller must hold this account's write lock in the current transaction.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void revokeAll(UUID accountId) {
        for (RefreshSession session : sessions.findAllForRevocation(accountId)) {
            session.setRevokedAt(OffsetDateTime.now(clock));
            sessions.save(session);
        }
    }

    private AccountView currentAccount(Account account) {
        if (!Account.ACTIVE_STATUS.equals(account.getStatus())) {
            throw new InvalidCredentialsException();
        }
        AccountView view = AccountViews.from(account, accounts.findRoleCodes(account.getId()));
        if (view.roles().isEmpty()) {
            throw new InvalidCredentialsException();
        }
        return view;
    }

    private boolean active(RefreshSession session) {
        return session.getRevokedAt() == null && session.getExpiresAt().isAfter(OffsetDateTime.now(clock));
    }

    private LoginTokens issueTokenPair(RefreshSession session, AccountView account) {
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
