package mastercookvn.mastercookvn.catalog.seed;

import java.util.List;

public final class InvalidCatalogSeedException extends RuntimeException {
	private final List<String> issues;

	public InvalidCatalogSeedException(List<String> issues) {
		this(issues, null);
	}


	InvalidCatalogSeedException(List<String> issues, Throwable cause) {
		super(String.join("\n", issues), cause == null ? null : safeCause(cause));
		this.issues = List.copyOf(issues);
	}


	public List<String> issues() {
		return issues;
	}


	private static Throwable safeCause(Throwable original) {
		var safe = new IllegalStateException("Resource processing failed: " + original.getClass().getName(),
				original.getCause() == null ? null : safeCause(original.getCause()));
		safe.setStackTrace(original.getStackTrace());
		return safe;
	}
}
