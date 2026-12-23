package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

final class CatalogCuration {
	private static final Pattern QUANTITY = Pattern
			.compile("^([0-9]+(?:[.,][0-9]+)?)\\s*(kg|g|ml|l|lít|con|quả|piece)$");

	private CatalogCuration() {
	}


	static BigDecimal quantity(String text, String targetUnit) {
		if (text == null) {
			throw new IllegalArgumentException("Quantity is required");
		}
		var matcher = QUANTITY.matcher(text.strip());
		if (!matcher.matches()) {
			throw new IllegalArgumentException("Unsupported quantity: " + text);
		}
		BigDecimal value = new BigDecimal(matcher.group(1).replace(',', '.'));
		String source = matcher.group(2);
		boolean mass = "g".equals(targetUnit) && ("g".equals(source) || "kg".equals(source));
		boolean volume = "ml".equals(targetUnit) && ("ml".equals(source) || "l".equals(source) || "lít".equals(source));
		boolean count = "piece".equals(targetUnit)
				&& ("con".equals(source) || "quả".equals(source) || "piece".equals(source));
		if (!mass && !volume && !count) {
			throw new IllegalArgumentException("Unapproved unit conversion");
		}
		if ("kg".equals(source) || "l".equals(source) || "lít".equals(source)) {
			value = value.multiply(new BigDecimal("1000"));
		}
		if (value.signum() <= 0 || value.stripTrailingZeros().scale() > 6
				|| (count && value.stripTrailingZeros().scale() > 0)) {
			throw new IllegalArgumentException("Quantity must be positive and within approved precision");
		}
		return value;
	}


	static BigDecimal samplePrice(String dishKey, BigDecimal recipeCost) {
		if (dishKey == null || dishKey.isBlank() || recipeCost == null || recipeCost.signum() < 0) {
			throw new IllegalArgumentException("A stable key and nonnegative cost are required");
		}
		byte[] hash;
		try {
			hash = MessageDigest.getInstance("SHA-256").digest(dishKey.getBytes(StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is required", exception);
		}
		int bucket = Byte.toUnsignedInt(hash[0]) % 11;
		BigDecimal multiplier = new BigDecimal(95 + bucket).movePointLeft(2);
		BigDecimal increment = new BigDecimal("500");
		BigDecimal frozenPrice = recipeCost.multiply(multiplier)
				.divide(new BigDecimal("0.35").multiply(increment), 0, RoundingMode.HALF_UP).multiply(increment)
				.max(increment);
		BigDecimal tariffIncrement = new BigDecimal("1000");
		return frozenPrice.divide(tariffIncrement, 0, RoundingMode.HALF_UP).multiply(tariffIncrement);
	}
}
