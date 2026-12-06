package mastercookvn.mastercookvn.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SearchPatternsTest {
	@Test
	void ignoresMissingSearchText() {
		assertThat(SearchPatterns.contains(null)).isNull();
		assertThat(SearchPatterns.contains("   ")).isNull();
	}


	@Test
	void buildsCaseInsensitiveContainsPattern() {
		assertThat(SearchPatterns.contains("  Gà Hấp ")).isEqualTo("%gà hấp%");
	}


	@Test
	void escapesLikeWildcards() {
		assertThat(SearchPatterns.contains("50%_off\\")).isEqualTo("%50\\%\\_off\\\\%");
	}
}
