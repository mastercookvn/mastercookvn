package mastercookvn.mastercookvn.catalog.seed;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

public final class CatalogSeedIds {
	private static final Set<String> ENTITY_TYPES = Set.of("category", "ingredient", "dish");

	private CatalogSeedIds() {
	}


	public static UUID id(String entityType, String stableKey) {
		if (entityType == null || !ENTITY_TYPES.contains(entityType) || stableKey == null
				|| !stableKey.matches("[a-z]+(?:-[a-z0-9]+)*")) {
			throw new IllegalArgumentException("Unsupported catalog seed entity type or stable key");
		}
		return UUID.nameUUIDFromBytes(
				("mastercookvn:catalog-seed:v1:" + entityType + ":" + stableKey).getBytes(StandardCharsets.UTF_8));
	}
}
