package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CatalogSeedSelectionTest {
	@Test
	void defaultsToAllDatasets() {
		var selection = CatalogSeedSelection.parse(null);
		for (var part : CatalogSeedSelection.Part.values()) {
			assertThat(selection.includes(part)).isTrue();
		}
		assertThat(selection.includesAnyBase()).isTrue();
	}


	@Test
	void parsesSubsetWithWhitespaceAndCaseInsensitiveNames() {
		var selection = CatalogSeedSelection.parse(" catalog , OPERATIONS , foodcost , SHOWCASE ");
		for (var part : CatalogSeedSelection.Part.values()) {
			assertThat(selection.includes(part)).isTrue();
		}
		var showcaseOnly = CatalogSeedSelection.parse("showcase");
		assertThat(showcaseOnly.includes(CatalogSeedSelection.Part.SHOWCASE)).isTrue();
		assertThat(showcaseOnly.includesAnyBase()).isFalse();
	}


	@ParameterizedTest
	@ValueSource(strings = {"", " ", "unknown", "catalog,", ",showcase", "catalog,catalog", "food-cost", "showcase,,"})
	void rejectsBlankUnknownAndDuplicateSelections(String value) {
		assertThatThrownBy(() -> CatalogSeedSelection.parse(value)).isInstanceOf(IllegalArgumentException.class);
	}
}
