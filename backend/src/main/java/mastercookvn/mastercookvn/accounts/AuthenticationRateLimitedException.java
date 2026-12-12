package mastercookvn.mastercookvn.accounts;

public final class AuthenticationRateLimitedException extends RuntimeException {
	private final long retryAfterSeconds;

	public AuthenticationRateLimitedException(long retryAfterSeconds) {
		super("Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau.");
		this.retryAfterSeconds = retryAfterSeconds;
	}


	public long retryAfterSeconds() {
		return retryAfterSeconds;
	}
}
