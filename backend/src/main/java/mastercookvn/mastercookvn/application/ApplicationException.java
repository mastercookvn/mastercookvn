package mastercookvn.mastercookvn.application;

import java.util.Map;
import java.util.Objects;

public class ApplicationException extends RuntimeException {
	public enum Kind {
		INVALID_INPUT, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT
	}

	private final Kind kind;

	private final String code;

	private final Map<String, Object> details;

	public ApplicationException(Kind kind, String code, String publicMessage) {
		this(kind, code, publicMessage, Map.of());
	}


	/**
	 * @param details public, client-safe values (such as the index of the invalid meal) returned beside the message
	 */
	public ApplicationException(Kind kind, String code, String publicMessage, Map<String, Object> details) {
		super(Objects.requireNonNull(publicMessage));
		this.kind = Objects.requireNonNull(kind);
		this.code = Objects.requireNonNull(code);
		this.details = Map.copyOf(details);
	}


	public Kind kind() {
		return kind;
	}


	public String code() {
		return code;
	}


	public Map<String, Object> details() {
		return details;
	}
}
