package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.Dish;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Lazy
@Profile("!api-review")
public class MealPricing {
	private final PricingCatalog catalog;

	private final HolidaySurchargePolicy holidays;

	private final BusinessClock clock;

	private final Validator validator;

	public MealPricing(PricingCatalog catalog, HolidaySurchargePolicy holidays, BusinessClock clock,
			Validator validator) {
		this.catalog = catalog;
		this.holidays = holidays;
		this.clock = clock;
		this.validator = validator;
	}


	public PriceBreakdown quote(MealInput request, BusinessSettingsView snapshot, BigDecimal distanceKm,
			BigDecimal agreedSurcharge) {
		validate(request, snapshot.values());
		return quote(new Selection(request, catalog.dishes(request)), snapshot.values(), distanceKm, agreedSurcharge);
	}


	Selection select(MealInput request, BusinessSettingsView snapshot) {
		validate(request, snapshot.values());
		return new Selection(request, catalog.dishes(request));
	}


	PriceBreakdown quote(Selection selection, BusinessSettingsInput settings, BigDecimal distanceKm,
			BigDecimal agreedSurcharge) {
		if (agreedSurcharge.signum() < 0 || (distanceKm != null && distanceKm.signum() < 0)) {
			throw new InvalidBookingException("Khoảng cách và phụ thu không được âm.");
		}
		var request = selection.meal();
		var dishAmount = selection.dishes().stream().map(Dish::getStandardPrice)
				.reduce(BigDecimal.ZERO, BigDecimal::add).multiply(BigDecimal.valueOf(request.servingTables()));
		var serviceAmount = catalog.serviceAmount(request.services());
		var date = request.startsAt().atZoneSameInstant(BusinessClock.ZONE).toLocalDate();
		return quote(new PricingBase(dishAmount, serviceAmount, date), settings, distanceKm, agreedSurcharge);
	}


	public PriceBreakdown quote(PricingBase base, BusinessSettingsInput settings, BigDecimal distanceKm,
			BigDecimal agreedSurcharge) {
		var dishAmount = base.dishAmount();
		var serviceAmount = base.serviceAmount();
		var delivery = distanceKm == null
				? BigDecimal.ZERO
				: distanceKm.subtract(settings.freeDeliveryRadiusKm()).max(BigDecimal.ZERO)
						.multiply(settings.deliveryFeePerKm());
		var holiday = dishAmount
				.multiply(holidays.rate(base.date(), settings.holidaySurchargeRate(), settings.tetSurchargeRate()));
		var surcharge = holiday.add(agreedSurcharge);
		var subtotal = dishAmount.add(serviceAmount).add(delivery).add(surcharge);
		var tax = subtotal.multiply(settings.taxRate());
		var unrounded = subtotal.add(tax);
		var total = unrounded.divide(settings.moneyRoundingUnit(), 0, RoundingMode.HALF_UP)
				.multiply(settings.moneyRoundingUnit());
		return PriceBreakdown.builder().dishAmount(dishAmount).serviceAmount(serviceAmount).deliveryFee(delivery)
				.surcharge(surcharge)
				.surchargeReason(holiday.signum() > 0 ? "Phụ thu ngày lễ theo chính sách hiện hành." : null)
				.taxRate(settings.taxRate()).taxAmount(tax).roundingDifference(total.subtract(unrounded)).total(total)
				.build();
	}


	private void validate(MealInput request, BusinessSettingsInput settings) {
		if (request == null || !validator.validate(request).isEmpty()) {
			throw new InvalidBookingException("Thông tin bữa tiệc không hợp lệ.");
		}
		if (!request.endsAt().isAfter(request.startsAt()) || request.setupTables() > request.servingTables()
				|| request.servingTables() < settings.minimumServingTables()) {
			throw new InvalidBookingException("Thời gian hoặc số bàn của bữa tiệc không hợp lệ.");
		}
		validateAdvanceDays(request, settings);
	}


	private void validateAdvanceDays(MealInput request, BusinessSettingsInput settings) {
		var date = request.startsAt().atZoneSameInstant(BusinessClock.ZONE).toLocalDate();
		long days = ChronoUnit.DAYS.between(clock.now().toLocalDate(), date);
		if (days < settings.minimumAdvanceBookingDays() || days > settings.maximumAdvanceBookingDays()) {
			throw new InvalidBookingException("Ngày tổ chức nằm ngoài khoảng đặt trước được phép.");
		}
	}

	record Selection(MealInput meal, List<Dish> dishes) {
	}

	public record PricingBase(BigDecimal dishAmount, BigDecimal serviceAmount, LocalDate date) {
	}
}
