package mastercookvn.mastercookvn.catalog.seed;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CatalogSeedIdsTest {
	@Test
	void stableIdsAreIndependentOfEntityDisplayNames() {
		assertThat(CatalogSeedIds.id("dish", "example-dish"))
				.isEqualTo(UUID.fromString("1f0ad0fb-8d14-39f8-8efe-380a692c4d98"))
				.isEqualTo(CatalogSeedIds.id("dish", "example-dish"))
				.isNotEqualTo(CatalogSeedIds.id("ingredient", "example-dish"))
				.isNotEqualTo(CatalogSeedIds.id("category", "example-dish"));
	}


	@Test
	void rejectsUnsupportedTypesAndInvalidKeys() {
		for (String type : new String[]{"recipe", "Dish", "", "catalog-v2"}) {
			assertThatIllegalArgumentException().isThrownBy(() -> CatalogSeedIds.id(type, "example-dish"));
		}
		assertThatIllegalArgumentException().isThrownBy(() -> CatalogSeedIds.id("dish", " "));
		assertThatIllegalArgumentException().isThrownBy(() -> CatalogSeedIds.id(null, "dish"));
		assertThatIllegalArgumentException().isThrownBy(() -> CatalogSeedIds.id("dish", null));
	}
}
