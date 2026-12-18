package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.validation.Validation;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.*;
import mastercookvn.mastercookvn.settings.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MealPricingTest {
	private final DishRepository dishes = mock(DishRepository.class);

	private final MenuSetRepository menus = mock(MenuSetRepository.class);

	private final MenuSetDishRepository memberships = mock(MenuSetDishRepository.class);

	private final ServiceRepository services = mock(ServiceRepository.class);

	private final SettingsService settings = mock(SettingsService.class);

	private MealPricing pricing;

	private BusinessSettingsView policy;

	private Dish dish;

	@BeforeEach
	void setUp() {
		var validator = Validation.buildDefaultValidatorFactory().getValidator();
		policy = new BusinessSettingsView(
				new SettingsValues(new BusinessDefaults(new BigDecimal("0.35"), new BigDecimal("500"), BigDecimal.ZERO),
						validator).defaults(),
				null, null);
		when(settings.currentSnapshot()).thenReturn(policy);
		pricing = new MealPricing(new PricingCatalog(dishes, menus, memberships, services),
				new HolidaySurchargePolicy(),
				new BusinessClock(Clock.fixed(Instant.parse("2027-01-01T18:00:00Z"), ZoneOffset.UTC)), validator);
		dish = new Dish();
		ReflectionTestUtils.setField(dish, "id", UUID.randomUUID());
		dish.setAvailable(true);
		dish.setStandardPrice(new BigDecimal("100000"));
		var category = new DishCategory();
		category.setActive(true);
		dish.setCategory(category);
		when(dishes.findById(dish.getId())).thenReturn(Optional.of(dish));
	}


	@Test
	void menuPriceIsSumOfDishes() {
		var menu = new MenuSet();
		ReflectionTestUtils.setField(menu, "id", UUID.randomUUID());
		menu.setAvailable(true);
		when(menus.findById(menu.getId())).thenReturn(Optional.of(menu));
		var second = new Dish();
		ReflectionTestUtils.setField(second, "id", UUID.randomUUID());
		second.setAvailable(true);
		second.setCategory(dish.getCategory());
		second.setStandardPrice(new BigDecimal("234567"));
		var firstLink = new MenuSetDish();
		firstLink.setDish(dish);
		var secondLink = new MenuSetDish();
		secondLink.setDish(second);
		when(memberships.findWithDishByMenuSetIdIn(List.of(menu.getId()))).thenReturn(List.of(firstLink, secondLink));
		assertThat(pricing.quote(meal().menuSetId(menu.getId()).dishIds(null).servingTables(2).build(), policy, null,
				BigDecimal.ZERO).dishAmount()).isEqualByComparingTo("669134");
	}


	@Test
	void rejectsEmptyOrMixedMenuSelection() {
		assertThatThrownBy(() -> quote(meal().dishIds(List.of()).build())).isInstanceOf(InvalidBookingException.class);
		assertThatThrownBy(() -> quote(meal().menuSetId(UUID.randomUUID()).build()))
				.isInstanceOf(InvalidBookingException.class);
		assertThatThrownBy(() -> quote(meal().dishIds(List.of(dish.getId(), dish.getId())).build()))
				.isInstanceOf(InvalidBookingException.class);
	}


	@Test
	void unavailableDishCannotBeBooked() {
		dish.setAvailable(false);
		assertThatThrownBy(() -> quote(meal().build())).isInstanceOf(InvalidBookingException.class);
		dish.setAvailable(true);
		dish.getCategory().setActive(false);
		assertThatThrownBy(() -> quote(meal().build())).isInstanceOf(InvalidBookingException.class);
	}


	@Test
	void fewerThanSixDishesOnlyWarns() {
		var estimate = estimator().estimate(new EstimateInput(List.of(meal().build())));
		assertThat(estimate.meals()).hasSize(1);
		assertThat(estimate.warnings()).singleElement().satisfies(warning -> {
			assertThat(warning.code()).isEqualTo("FEWER_THAN_RECOMMENDED_DISHES");
			assertThat(warning.mealIndex()).isZero();
		});
	}


	@Test
	void deliveryAtTenAndBeyondTwentyKilometres() {
		assertThat(pricing.quote(meal().build(), policy, BigDecimal.TEN, BigDecimal.ZERO).deliveryFee()).isZero();
		assertThat(pricing.quote(meal().build(), policy, new BigDecimal("25"), BigDecimal.ZERO).deliveryFee())
				.isEqualByComparingTo("225000");
	}


	@Test
	void roundsFinalMealOnly() {
		dish.setStandardPrice(new BigDecimal("1000250"));
		var price = quote(meal().build());
		assertThat(price.dishAmount()).isEqualByComparingTo("1000250");
		assertThat(price.total()).isEqualByComparingTo("1000500");
		assertThat(price.roundingDifference()).isEqualByComparingTo("250");
	}


	@Test
	void fractionalServicesDeliveryAndTaxAreNotRoundedBeforeTheFinalTotal() {
		dish.setStandardPrice(new BigDecimal("1000001"));
		var validator = Validation.buildDefaultValidatorFactory().getValidator();
		var taxed = new BusinessSettingsView(new SettingsValues(
				new BusinessDefaults(new BigDecimal("0.35"), new BigDecimal("500"), new BigDecimal("0.08")), validator)
				.defaults(), null, null);
		var service = new mastercookvn.mastercookvn.catalog.Service();
		ReflectionTestUtils.setField(service, "id", UUID.randomUUID());
		service.setActive(true);
		service.setUnitPrice(new BigDecimal("333"));
		when(services.findById(service.getId())).thenReturn(Optional.of(service));
		var request = meal().services(List.of(new ServiceSelection(service.getId(), new BigDecimal("0.1")))).build();
		var price = pricing.quote(request, taxed, new BigDecimal("10.001"), new BigDecimal("2"));
		assertThat(price.serviceAmount()).isEqualByComparingTo("33.3");
		assertThat(price.deliveryFee()).isEqualByComparingTo("15");
		assertThat(price.taxAmount()).isEqualByComparingTo("80004.104");
		assertThat(price.total()).isEqualByComparingTo("1080000");
		assertThat(price.roundingDifference()).isEqualByComparingTo("-55.404");
	}


	@Test
	void datesAtThreeAndNinetyDays() {
		quote(meal().startsAt(java.time.OffsetDateTime.parse("2027-01-05T11:00:00+07:00"))
				.endsAt(java.time.OffsetDateTime.parse("2027-01-05T14:00:00+07:00")).build());
		quote(meal().startsAt(java.time.OffsetDateTime.parse("2027-04-02T11:00:00+07:00"))
				.endsAt(java.time.OffsetDateTime.parse("2027-04-02T14:00:00+07:00")).build());
		assertThatThrownBy(() -> quote(meal().startsAt(java.time.OffsetDateTime.parse("2027-01-04T11:00:00+07:00"))
				.endsAt(java.time.OffsetDateTime.parse("2027-01-04T14:00:00+07:00")).build()))
				.isInstanceOf(InvalidBookingException.class);
		assertThatThrownBy(() -> quote(meal().startsAt(java.time.OffsetDateTime.parse("2027-04-03T11:00:00+07:00"))
				.endsAt(java.time.OffsetDateTime.parse("2027-04-03T14:00:00+07:00")).build()))
				.isInstanceOf(InvalidBookingException.class);
		assertThatThrownBy(() -> quote(meal().setupTables(2).build())).isInstanceOf(InvalidBookingException.class);
		assertThatThrownBy(() -> quote(meal().endsAt(meal().build().startsAt()).build()))
				.isInstanceOf(InvalidBookingException.class);
	}


	@Test
	void holidayBaseExcludesServicesDeliveryAndAgreedSurchargeAndUsesVietnamDate() {
		dish.setStandardPrice(new BigDecimal("10000000"));
		var service = new mastercookvn.mastercookvn.catalog.Service();
		ReflectionTestUtils.setField(service, "id", UUID.randomUUID());
		service.setActive(true);
		service.setUnitPrice(new BigDecimal("123456"));
		when(services.findById(service.getId())).thenReturn(Optional.of(service));
		var request = meal().startsAt(java.time.OffsetDateTime.parse("2027-02-05T18:00:00Z"))
				.endsAt(java.time.OffsetDateTime.parse("2027-02-06T14:00:00+07:00"))
				.services(List.of(new ServiceSelection(service.getId(), new BigDecimal("1.5")))).build();
		var price = pricing.quote(request, policy, new BigDecimal("25"), new BigDecimal("50000"));
		assertThat(price.surcharge()).isEqualByComparingTo("2050000");
		assertThat(price.serviceAmount()).isEqualByComparingTo("185184");
		assertThat(price.deliveryFee()).isEqualByComparingTo("225000");
	}


	@Test
	void estimateHasNoPersistenceSideEffects() {
		var estimate = estimator().estimate(new EstimateInput(List.of(meal().build(), meal().build())));
		assertThat(estimate.binding()).isFalse();
		assertThat(estimate.total()).isEqualByComparingTo("200000");
		assertThat(estimate.meals()).allSatisfy(item -> assertThat(item.deliveryFeePending()).isTrue());
		verify(settings, times(1)).currentSnapshot();
		verify(dishes, never()).save(any());
		verify(menus, never()).save(any());
		verify(services, never()).save(any());
	}


	private PriceBreakdown quote(MealInput request) {
		return pricing.quote(request, policy, null, BigDecimal.ZERO);
	}


	private BookingEstimates estimator() {
		return new BookingEstimates(pricing, settings);
	}


	private MealInput.MealInputBuilder meal() {
		return MealInput.builder().eventType("Tiệc riêng").address("Hà Nội")
				.startsAt(java.time.OffsetDateTime.parse("2027-01-10T11:00:00+07:00"))
				.endsAt(java.time.OffsetDateTime.parse("2027-01-10T14:00:00+07:00")).servingTables(1).setupTables(1)
				.setupChairs(10).dishIds(List.of(dish.getId())).services(List.of());
	}
}
