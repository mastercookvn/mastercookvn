package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;

/**
 * Meal price (BR04): standard dish prices × serving tables, plus services, delivery fee, agreed and holiday surcharges, plus
 * tax; the meal total is rounded to the nearest rounding unit (TS26, half up). Each amount is rounded to whole đồng
 * where it is stored, never in between.
 */
final class BookingPricing {
	private BookingPricing() {
	}


	static BigDecimal dishAmount(Collection<BigDecimal> standardUnitPrices, int servingTables) {
		return standardUnitPrices.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
				.multiply(BigDecimal.valueOf(servingTables));
	}


	static BigDecimal serviceAmount(Collection<ServiceLine> lines) {
		return lines.stream().map(line -> line.unitPrice().multiply(line.quantity()))
				.reduce(BigDecimal.ZERO, BigDecimal::add).setScale(0, RoundingMode.HALF_UP);
	}


	/** max(0, distance − free radius) × fee per km (TS15, TS16). */
	static BigDecimal deliveryFee(BigDecimal distanceKm, BigDecimal freeRadiusKm, BigDecimal feePerKm) {
		BigDecimal chargedKm = distanceKm.subtract(freeRadiusKm).max(BigDecimal.ZERO);
		return chargedKm.multiply(feePerKm).setScale(0, RoundingMode.HALF_UP);
	}


	static PriceBreakdown price(MealCharges charges, BigDecimal taxRate, BigDecimal roundingUnit) {
		BigDecimal taxable = charges.dishAmount().add(charges.serviceAmount()).add(charges.deliveryFee())
				.add(charges.surcharge()).add(charges.holidaySurcharge());
		BigDecimal tax = taxable.multiply(taxRate).setScale(0, RoundingMode.HALF_UP);
		BigDecimal exact = taxable.add(tax);
		BigDecimal total = exact.divide(roundingUnit, 0, RoundingMode.HALF_UP).multiply(roundingUnit);
		return new PriceBreakdown(charges.dishAmount(), charges.serviceAmount(), charges.deliveryFee(),
				charges.surcharge(), charges.surchargeReason(), charges.holidaySurcharge(), taxRate, tax,
				total.subtract(exact), total);
	}


	record ServiceLine(BigDecimal unitPrice, BigDecimal quantity) {
	}
}
