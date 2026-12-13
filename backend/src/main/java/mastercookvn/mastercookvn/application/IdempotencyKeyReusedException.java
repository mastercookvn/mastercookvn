package mastercookvn.mastercookvn.application;

public final class IdempotencyKeyReusedException extends ApplicationException {
	public IdempotencyKeyReusedException() {
		super(Kind.CONFLICT, "IDEMPOTENCY_KEY_REUSED", "Idempotency-Key đã được dùng cho một yêu cầu khác.");
	}
}
