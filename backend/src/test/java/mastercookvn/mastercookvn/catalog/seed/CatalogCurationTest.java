package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogCurationTest {
	@Test
	void convertsDecimalCommaWithoutFloatingPoint() {
		assertThat(CatalogCuration.quantity("1,2kg", "g")).isEqualByComparingTo("1200");
		assertThat(CatalogCuration.quantity("0,5l", "ml")).isEqualByComparingTo("500");
		assertThat(CatalogCuration.quantity("1 lít", "ml")).isEqualByComparingTo("1000");
		assertThat(CatalogCuration.quantity("0,000001g", "g")).isEqualByComparingTo("0.000001");
	}


	@Test
	void onlyApprovedCountUnitsAreConverted() {
		for (String value : new String[]{"20 con", "6 quả", "2 piece"}) {
			assertThat(CatalogCuration.quantity(value, "piece")).isPositive();
		}
		for (String value : new String[]{"1kg", "2 bó", "1ml", "0 quả", "1,5 con"}) {
			assertThatThrownBy(() -> CatalogCuration.quantity(value, "piece"))
					.isInstanceOf(IllegalArgumentException.class);
		}
	}


	@Test
	void rejectsAmbiguousOrCrossDimensionQuantities() {
		for (String value : new String[]{"1kg", "nửa lít", "-1ml", "0ml", "1,000,000ml", "1.000,5ml", "0.0000001ml"}) {
			assertThatThrownBy(() -> CatalogCuration.quantity(value, "ml"))
					.isInstanceOf(IllegalArgumentException.class);
		}
		assertThatThrownBy(() -> CatalogCuration.quantity("1ml", "g")).isInstanceOf(IllegalArgumentException.class);
	}


	@Test
	void samplePricesAreFrozenByKeyAndRoundHalfUpToOneThousand() {
		BigDecimal cost = new BigDecimal("35000");
		BigDecimal first = CatalogCuration.samplePrice("white-rice", cost);
		assertThat(first).isEqualByComparingTo("101000");
		assertThat(first).isEqualByComparingTo(CatalogCuration.samplePrice("white-rice", cost));
		assertThat(first).isPositive();
		assertThat(first.remainder(new BigDecimal("1000"))).isZero();
		assertThat(CatalogCuration.samplePrice("white-rice", BigDecimal.ZERO)).isEqualByComparingTo("1000");
		assertThatThrownBy(() -> CatalogCuration.samplePrice("rice", new BigDecimal("-1")))
				.isInstanceOf(IllegalArgumentException.class);
	}


	@Test
	void usesUnsignedHashByteAndHalfUpAtExactTie() {
		assertThat(CatalogCuration.samplePrice("beef", new BigDecimal("35000"))).isEqualByComparingTo("100000");
		assertThat(CatalogCuration.samplePrice("white-rice", new BigDecimal("8750"))).isEqualByComparingTo("26000");
	}
}
