package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;

/** The untaxed parts of a meal price, each already in whole đồng. */
record MealCharges(BigDecimal dishAmount, BigDecimal serviceAmount, BigDecimal deliveryFee, BigDecimal surcharge,
		String surchargeReason, BigDecimal holidaySurcharge) {
}
