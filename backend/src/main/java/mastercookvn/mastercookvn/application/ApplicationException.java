package mastercookvn.mastercookvn.application;

import java.util.Objects;

public final class ApplicationException extends RuntimeException {
	public enum Kind {
		INVALID_INPUT, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT
	}

	private final Kind kind;

	private final String code;

	public ApplicationException(Kind kind, String code, String publicMessage) {
		super(Objects.requireNonNull(publicMessage));
		this.kind = Objects.requireNonNull(kind);
		this.code = Objects.requireNonNull(code);
	}


	public Kind kind() {
		return kind;
	}


	public String code() {
		return code;
	}
}
