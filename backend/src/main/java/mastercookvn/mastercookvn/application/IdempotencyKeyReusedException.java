package mastercookvn.mastercookvn.application;

public final class IdempotencyKeyReusedException extends ApplicationException {
	public IdempotencyKeyReusedException() {
		super(Kind.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
				"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
	}
}
