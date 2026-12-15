package mastercookvn.mastercookvn.booking;

import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;

/** Copies a computed breakdown onto the stored meal price. */
final class MealPrices {
	private MealPrices() {
	}


	static void apply(MealPrice price, PriceBreakdown breakdown) {
		price.setDishAmount(breakdown.dishAmount());
		price.setServiceAmount(breakdown.serviceAmount());
		price.setDeliveryFee(breakdown.deliveryFee());
		price.setSurcharge(breakdown.surcharge());
		price.setSurchargeReason(breakdown.surchargeReason());
		price.setHolidaySurcharge(breakdown.holidaySurcharge());
		price.setTaxRate(breakdown.taxRate());
		price.setTaxAmount(breakdown.taxAmount());
		price.setRoundingDifference(breakdown.roundingDifference());
		price.setTotal(breakdown.total());
	}
}
