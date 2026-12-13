package mastercookvn.mastercookvn.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeightedPurchasePriceTest {
	private static final OffsetDateTime WINDOW_START = OffsetDateTime.parse("2026-11-01T00:00:00+07:00");

	@Test
	void weightsThreeTenDayIntervalsFromOldestToNewest() {
		BigDecimal price = WeightedPurchasePrice.proposedPrice(WINDOW_START,
				List.of(purchase("2026-11-05T09:00:00+07:00", "10", "60000"),
						purchase("2026-11-15T09:00:00+07:00", "10", "70000"),
						purchase("2026-11-25T09:00:00+07:00", "10", "80000")));

		assertThat(price).isEqualByComparingTo("71000");
	}


	@Test
	void intervalBoundariesBelongToTheNewerInterval() {
		BigDecimal lastMomentOfFirst = WeightedPurchasePrice.proposedPrice(WINDOW_START,
				List.of(purchase("2026-11-10T23:59:59+07:00", "1", "100"),
						purchase("2026-11-30T23:59:59+07:00", "1", "200")));
		BigDecimal startOfSecond = WeightedPurchasePrice.proposedPrice(WINDOW_START,
				List.of(purchase("2026-11-11T00:00:00+07:00", "1", "100"),
						purchase("2026-11-30T23:59:59+07:00", "1", "200")));
		BigDecimal startOfThird = WeightedPurchasePrice.proposedPrice(WINDOW_START,
				List.of(purchase("2026-11-21T00:00:00+07:00", "1", "100"),
						purchase("2026-11-30T23:59:59+07:00", "1", "200")));

		assertThat(lastMomentOfFirst).isEqualByComparingTo("157");
		assertThat(startOfSecond).isEqualByComparingTo("157");
		assertThat(startOfThird).isEqualByComparingTo("150");
	}


	@Test
	void weighsByQuantityAndRoundsOnceToWholeDong() {
		BigDecimal price = WeightedPurchasePrice.proposedPrice(WINDOW_START,
				List.of(purchase("2026-11-02T09:00:00+07:00", "3", "10"),
						purchase("2026-11-28T09:00:00+07:00", "1", "11")));

		assertThat(price).isEqualByComparingTo("10");
	}


	private static WeightedPurchasePrice.Purchase purchase(String at, String quantity, String unitPrice) {
		return new WeightedPurchasePrice.Purchase(OffsetDateTime.parse(at), new BigDecimal(quantity),
				new BigDecimal(unitPrice));
	}
}
