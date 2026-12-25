package mastercookvn.mastercookvn.catalog.seed;

import lombok.Builder;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedDataset.Counts;

@Builder
public record CatalogSeedResult(Status status, String version, String checksum, Counts counts) {
	public enum Status {
		APPLIED, ALREADY_APPLIED, SKIPPED
	}
}
