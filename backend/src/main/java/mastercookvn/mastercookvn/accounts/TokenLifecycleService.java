package mastercookvn.mastercookvn.accounts;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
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

	private final RefreshCredentialStore credentials;

	private final AccountRepository accounts;

	private final JwtAccessTokens accessTokens;

	private final RefreshFamilyRevocation revocation;

	private final SecureRandom random = new SecureRandom();

	public TokenLifecycleService(RefreshCredentialStore credentials, AccountRepository accounts,
			JwtAccessTokens accessTokens, RefreshFamilyRevocation revocation) {
		this.credentials = credentials;
		this.accounts = accounts;
		this.accessTokens = accessTokens;
		this.revocation = revocation;
	}


	@Transactional
	public LoginTokens issue(UUID accountId) {
		Account locked = accounts.findForUpdate(accountId).orElseThrow(InvalidCredentialsException::new);
		AccountView account = currentAccount(locked);
		var session = credentials.createFamily(locked);
		return issueTokenPair(session, account);
	}


	@Transactional(noRollbackFor = InvalidRefreshTokenException.class)
	public LoginTokens refresh(RefreshCredentials request) {
		UUID accountId = credentials.findAccountId(request.refreshToken())
				.orElseThrow(InvalidRefreshTokenException::new);
		Account locked = accounts.findForUpdate(accountId).orElseThrow(InvalidRefreshTokenException::new);
		var credential = credentials.lock(request.refreshToken(), accountId)
				.orElseThrow(InvalidRefreshTokenException::new);
		RefreshSession session = credential.session();
		if (!credentials.usable(credential)) {
			credentials.revoke(session);
			throw new InvalidRefreshTokenException();
		}
		AccountView account;
		try {
			account = currentAccount(locked);
		} catch (InvalidCredentialsException exception) {
			credentials.revoke(session);
			throw new InvalidRefreshTokenException();
		}
		credentials.consume(credential);
		return issueTokenPair(session, account);
	}


	@Transactional
	public void revoke(RefreshCredentials request) {
		var accountId = credentials.findAccountId(request.refreshToken());
		if (accountId.isEmpty() || accounts.findForUpdate(accountId.get()).isEmpty()) {
			return;
		}
		credentials.lock(request.refreshToken(), accountId.get())
				.ifPresent(credential -> credentials.revoke(credential.session()));
	}


	@Transactional(readOnly = true)
	public AccountView authenticate(UUID accountId, UUID sessionId) {
		credentials.requireActiveFamily(accountId, sessionId);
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
		revocation.revokeAll(accountId);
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


	private LoginTokens issueTokenPair(RefreshSession session, AccountView account) {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		credentials.remember(session, value);
		return new LoginTokens(accessTokens.issue(account.id(), session.getId()), TokenType.Bearer,
				JwtAccessTokens.LIFETIME.toSeconds(), value, account);
	}
}
