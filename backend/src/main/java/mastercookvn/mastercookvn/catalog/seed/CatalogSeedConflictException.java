package mastercookvn.mastercookvn.catalog.seed;

public final class CatalogSeedConflictException extends RuntimeException {
	private final Reason reason;

	public CatalogSeedConflictException(Reason reason) {
		super("Catalog seed conflict: " + reason.name());
		this.reason = reason;
	}


	public Reason reason() {
		return reason;
	}

	public enum Reason {
		CHECKSUM_CONFLICT, UPGRADE_UNSUPPORTED, EXISTING_CATALOG_CONFLICT, ACCOUNT_PREFLIGHT_FAILED, EXISTING_OPERATIONS_CONFLICT, EXISTING_FOOD_COST_CONFLICT, EXISTING_SHOWCASE_CONFLICT, MISSING_DEPENDENCY
	}
}
