package mastercookvn.mastercookvn.booking;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.api.ApiTypes;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import mastercookvn.mastercookvn.application.IdempotencyKeyReusedException;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractView;
import mastercookvn.mastercookvn.contracts.ContractNotFoundException;
import mastercookvn.mastercookvn.contracts.ContractQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
@Import({BookingServiceIT.FixedClock.class, BookingServiceIT.TestAccount.class})
class BookingServiceIT {
	private static final PageQuery DEFAULT_PAGE = new PageQuery(null, null, null);

	private static final OffsetDateTime STARTS_AT = OffsetDateTime.parse("2026-12-10T11:00:00+07:00");

	private static final OffsetDateTime ENDS_AT = OffsetDateTime.parse("2026-12-10T14:00:00+07:00");

	@Autowired
	private BookingOperations booking;

	@Autowired
	private ContractQueryService contracts;

	@Autowired
	private JdbcTemplate jdbc;

	@PersistenceContext
	private EntityManager entityManager;

	private UUID consultant;

	private UUID customerAccount;

	private UUID customer;

	private UUID braisedPork;

	private UUID steamedFish;

	private UUID decoration;

	private UUID plates;

	private UUID tents;

	@BeforeEach
	void isolateBookingData() {
		// Everything below is rolled back with the test transaction; it only hides data other tests may have left.
		jdbc.update("delete from deposit_refund_tiers");
		jdbc.update("delete from business_settings");
		jdbc.update("update equipment_types set active = false");
		jdbc.update("update staff set status = 'INACTIVE'");
		jdbc.update("update meals set status = 'CANCELLED' where starts_at < ? and ends_at > ?",
				STARTS_AT.plusDays(2), STARTS_AT.minusDays(2));

		consultant = account("0900000301", "CONSULTANT");
		customer = UUID.randomUUID();
		jdbc.update("insert into customers (id, name, phone) values (?, 'Nguyễn Thị Lan', '0900000302')", customer);
		customerAccount = account("0900000302", "CUSTOMER");
		jdbc.update("update accounts set customer_id = ? where id = ?", customer, customerAccount);

		UUID category = UUID.randomUUID();
		jdbc.update("insert into dish_categories (id, name, sort_order, active) values (?, 'ITBK Món chính', 0, true)",
				category);
		braisedPork = dish(category, "ITBK Thịt kho", "450000");
		steamedFish = dish(category, "ITBK Cá hấp", "600000");
		decoration = UUID.randomUUID();
		jdbc.update("""
				insert into services (id, name, unit, unit_price, active)
				values (?, 'ITBK Trang trí', 'gói', 1500000, true)
				""", decoration);

		plates = equipmentType("ITBK Đĩa", "PERSON", "1", "0.1", 150, 10);
		tents = equipmentType("ITBK Rạp", "MANUAL", null, null, 5, 0);
		staff("SERVER", 3);
		staff("COOK", 2);
		staff("DRIVER", 2);
	}


	@AfterEach
	void signOut() {
		SIGNED_IN.set(null);
	}


	@Test
	void customerOrderIsSurveyedPlannedAcceptedAndIssuedAsAContract() {
		signIn(customerAccount);
		EstimateView estimate = booking.estimate(new EstimateInput(List.of(meal())));
		assertThat(estimate.binding()).isFalse();
		assertThat(estimate.total()).isEqualByComparingTo("12000000");
		assertThat(estimate.meals().getFirst().deliveryFeePending()).isTrue();
		assertThat(estimate.warnings()).extracting(BookingWarning::code).containsExactly("DISH_COUNT_BELOW_RECOMMENDED");

		UUID orderKey = UUID.randomUUID();
		OrderView created = booking.createOrder(orderKey, new CustomerOrderInput("Gọi trước khi đến", List.of(meal())));
		assertThat(created.status()).isEqualTo(ApiTypes.OrderStatus.PENDING);
		assertThat(created.channel()).isEqualTo(ApiTypes.OrderChannel.ONLINE);
		assertThat(created.customer().id()).isEqualTo(customer);
		assertThat(created.code()).startsWith("DH-");
		assertThat(created.total()).isEqualByComparingTo("12000000");
		assertThat(created.meals()).singleElement().satisfies(meal -> {
			assertThat(meal.status()).isEqualTo(ApiTypes.MealStatus.PLANNED);
			assertThat(meal.dishes()).hasSize(2);
			assertThat(meal.price().dishAmount()).isEqualByComparingTo("10500000");
			assertThat(meal.price().serviceAmount()).isEqualByComparingTo("1500000");
		});
		assertThat(booking.createOrder(orderKey, new CustomerOrderInput(null, List.of(meal()))).id())
				.isEqualTo(created.id());
		UUID mealId = created.meals().getFirst().id();

		signIn(consultant);
		assertThatThrownBy(() -> booking.accept(created.id(), UUID.randomUUID()))
				.isInstanceOf(MealSurveyMissingException.class);
		SurveyView survey = booking.survey(mealId, survey("14.5", "200000", "300000"));
		assertThat(survey.deliveryFee()).isEqualByComparingTo("67500");
		assertThat(survey.answers()).hasSize(2);
		assertThatThrownBy(() -> booking.accept(created.id(), UUID.randomUUID()))
				.isInstanceOf(ResourcePlanMissingException.class);
		assertThatThrownBy(() -> booking.resourcePlan(mealId, plan(ENDS_AT.plusHours(6))))
				.isInstanceOf(ResourceWindowInvalidException.class);
		MealView planned = booking.resourcePlan(mealId, plan(ENDS_AT.plusHours(13)));
		assertThat(planned.price().holidaySurcharge()).isEqualByComparingTo("300000");
		assertThat(planned.price().total()).isEqualByComparingTo("12567500");

		AvailabilityView availability = booking.availability(created.id());
		assertThat(availability.sufficient()).isTrue();
		MealAvailability mealAvailability = availability.meals().getFirst();
		assertThat(mealAvailability.staffStartsAt()).isAtSameInstantAs(STARTS_AT.minusHours(3));
		assertThat(mealAvailability.equipment()).extracting(EquipmentAvailability::equipmentTypeId,
				EquipmentAvailability::required, EquipmentAvailability::usableOwned)
				.containsExactlyInAnyOrder(tuple(plates, 110, 140),
						tuple(tents, 2, 5));

		UUID acceptKey = UUID.randomUUID();
		OrderView accepted = booking.accept(created.id(), acceptKey);
		assertThat(accepted.status()).isEqualTo(ApiTypes.OrderStatus.ACCEPTED);
		assertThat(accepted.temporaryHoldExpiresAt()).isAtSameInstantAs(OffsetDateTime.parse("2026-12-02T01:05:00Z"));
		assertThat(accepted.contractId()).isNotNull();
		assertThat(booking.accept(created.id(), acceptKey).contractId()).isEqualTo(accepted.contractId());
		flushAndClear();

		assertThat(jdbc.queryForList("""
				select equipment_type_id, quantity, status from equipment_reservations
				where meal_id = ? order by quantity
				""", mealId)).extracting(row -> row.get("quantity"), row -> row.get("status")).containsExactly(
				tuple(2, "TEMPORARY"), tuple(110, "TEMPORARY"));
		assertThat(jdbc.queryForObject("select count(*) from meal_compensation_prices where meal_id = ?", Long.class,
				mealId)).isEqualTo(2);

		signIn(customerAccount);
		ContractView contract = contracts.contract(accepted.contractId());
		assertThat(contract.status()).isEqualTo(ApiTypes.ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT);
		assertThat(contract.depositDeadline()).isAtSameInstantAs(accepted.temporaryHoldExpiresAt());
		assertThat(contract.originalTotalValue()).isEqualByComparingTo("12567500");
		assertThat(contract.requiredDeposit()).isEqualByComparingTo("6283750");
		assertThat(contract.balance()).isEqualByComparingTo("12567500");
		assertThat(contract.contentVersion()).hasSize(64);
		assertThat(contract.termsSnapshot()).contains("50%");
		assertThat(contract.issuedMeals()).singleElement()
				.satisfies(meal -> {
					assertThat(meal.compensationPrices()).hasSize(2);
					assertThat(meal.price().holidaySurcharge()).isEqualByComparingTo("300000");
				});
		assertThat(booking.orders(null, null, null, null, null, DEFAULT_PAGE).items())
				.extracting(OrderSummary::id).containsExactly(created.id());
	}


	@Test
	void acceptanceNeedsEnoughEquipmentAndStaffAndIgnoresExpiredHolds() {
		UUID first = surveyedAndPlannedOrder("0900000311", "Trần Văn Bình");
		booking.accept(first, UUID.randomUUID());
		UUID second = surveyedAndPlannedOrder("0900000312", "Lê Thị Cúc");

		AvailabilityView availability = booking.availability(second);
		assertThat(availability.sufficient()).isFalse();
		MealAvailability meal = availability.meals().getFirst();
		assertThat(meal.equipment()).filteredOn(line -> line.equipmentTypeId().equals(plates)).singleElement()
				.satisfies(line -> {
					assertThat(line.overlappingReserved()).isEqualTo(110);
					assertThat(line.shortage()).isEqualTo(80);
				});
		assertThat(meal.staff()).filteredOn(line -> line.position() == ApiTypes.StaffPosition.SERVER).singleElement()
				.satisfies(line -> assertThat(line.shortage()).isEqualTo(3));
		assertThatThrownBy(() -> booking.accept(second, UUID.randomUUID()))
				.isInstanceOf(InsufficientResourcesException.class);

		jdbc.update("update equipment_reservations set temporary_expires_at = ? where status = 'TEMPORARY'",
				OffsetDateTime.parse("2026-12-01T01:00:00Z"));
		jdbc.update("update orders set temporary_hold_expires_at = ? where id = ?",
				OffsetDateTime.parse("2026-12-01T01:00:00Z"), first);
		assertThat(booking.availability(second).sufficient()).isTrue();

		OrderView rejected = booking.reject(second, new RejectOrder("Khách đổi ý"));
		assertThat(rejected.status()).isEqualTo(ApiTypes.OrderStatus.REJECTED);
		assertThat(rejected.meals()).extracting(MealView::status).containsOnly(ApiTypes.MealStatus.CANCELLED);
		assertThatThrownBy(() -> booking.accept(second, UUID.randomUUID())).isInstanceOf(OrderNotPendingException.class);
	}


	@Test
	void mealsOutsideTheBookingRulesAreRejectedWithTheirPosition() {
		signIn(customerAccount);
		MealInput tooSoon = meal(OffsetDateTime.parse("2026-12-03T11:00:00+07:00"), 10, 9, List.of(braisedPork));
		MealInput tooManySetupTables = meal(STARTS_AT, 10, 11, List.of(braisedPork));

		assertThatThrownBy(() -> booking.estimate(new EstimateInput(List.of(meal(), tooSoon))))
				.isInstanceOf(BookingDateOutOfRangeException.class).satisfies(error -> assertThat(
						((BookingDateOutOfRangeException) error).details()).containsEntry("mealIndex", 1));
		assertThatThrownBy(() -> booking.estimate(new EstimateInput(List.of(tooManySetupTables))))
				.isInstanceOf(SetupTablesExceedServingTablesException.class);
		assertThatThrownBy(() -> booking.estimate(new EstimateInput(List.of(meal(STARTS_AT, 10, 9, List.of())))))
				.isInstanceOf(MenuSelectionInvalidException.class);
		jdbc.update("update dishes set available = false where id = ?", steamedFish);
		assertThatThrownBy(() -> booking.estimate(new EstimateInput(List.of(meal()))))
				.isInstanceOf(DishUnavailableException.class);
	}


	@Test
	void bookingOnBehalfReusesAProfileOnlyAfterTheConsultantConfirmsIt() {
		signIn(consultant);
		OnBehalfOrderInput differentName = new OnBehalfOrderInput("Nguyễn Lan", "+84 900 000 302", null, null, null,
				List.of(meal()));
		assertThatThrownBy(() -> booking.createOnBehalf(UUID.randomUUID(), differentName))
				.isInstanceOf(CustomerNameMismatchException.class).satisfies(error -> assertThat(
						((CustomerNameMismatchException) error).details()).containsEntry("existingCustomerId", customer));

		OrderView confirmed = booking.createOnBehalf(UUID.randomUUID(), new OnBehalfOrderInput("Nguyễn Lan",
				"0900000302", customer, null, null, List.of(meal())));
		assertThat(confirmed.customer().id()).isEqualTo(customer);
		assertThat(confirmed.customer().name()).isEqualTo("Nguyễn Thị Lan");
		assertThat(confirmed.channel()).isEqualTo(ApiTypes.OrderChannel.ON_BEHALF);

		OrderView sameName = booking.createOnBehalf(UUID.randomUUID(), new OnBehalfOrderInput("  nguyễn  thị lan ",
				"0900000302", null, null, null, List.of(meal())));
		assertThat(sameName.customer().id()).isEqualTo(customer);
		UUID reusedKey = UUID.randomUUID();
		booking.createOnBehalf(reusedKey, new OnBehalfOrderInput("Phạm Minh", "0900000303", null, "Thủ Đức", null,
				List.of(meal())));

		signIn(customerAccount);
		assertThatThrownBy(() -> booking.createOrder(reusedKey, new CustomerOrderInput(null, List.of(meal()))))
				.isInstanceOf(IdempotencyKeyReusedException.class);
	}


	@Test
	void customersOnlySeeTheirOwnOrdersAndContracts() {
		signIn(consultant);
		OrderView other = booking.createOnBehalf(UUID.randomUUID(), new OnBehalfOrderInput("Phạm Minh", "0900000304",
				null, null, null, List.of(meal())));

		signIn(customerAccount);
		assertThatThrownBy(() -> booking.order(other.id())).isInstanceOf(OrderNotFoundException.class);
		assertThatThrownBy(() -> booking.meal(other.meals().getFirst().id()))
				.isInstanceOf(MealNotFoundException.class);
		assertThat(booking.orders(null, null, null, "Phạm", other.customer().id(), DEFAULT_PAGE).items()).isEmpty();
		assertThatThrownBy(() -> contracts.contract(UUID.randomUUID())).isInstanceOf(ContractNotFoundException.class);
	}


	private UUID surveyedAndPlannedOrder(String phone, String name) {
		signIn(consultant);
		OrderView order = booking.createOnBehalf(UUID.randomUUID(),
				new OnBehalfOrderInput(name, phone, null, null, null, List.of(meal())));
		UUID mealId = order.meals().getFirst().id();
		booking.survey(mealId, survey("5", "0", null));
		booking.resourcePlan(mealId, plan(ENDS_AT.plusHours(13)));
		return order.id();
	}


	private MealInput meal() {
		return meal(STARTS_AT, 10, 9, List.of(braisedPork, steamedFish));
	}


	private MealInput meal(OffsetDateTime startsAt, int servingTables, int setupTables, List<UUID> dishes) {
		return new MealInput("Tiệc gia đình", "12 Lê Lợi, Quận 1", startsAt, startsAt.plusHours(3), servingTables,
				setupTables, setupTables * 10, null, dishes,
				List.of(new ServiceSelection(decoration, BigDecimal.ONE)), "Chị Lan", "0900000302", null);
	}


	private static SurveyInput survey(String distanceKm, String surcharge, String holidaySurcharge) {
		return new SurveyInput(new BigDecimal(distanceKm), "Nhà phố, có điện nước",
				List.of(new SurveyAnswerInput(1, "Có thang máy?", "Không"),
						new SurveyAnswerInput(0, "Chỗ nấu?", "Sân sau")),
				new BigDecimal(surcharge), "Tầng 4 không thang máy",
				holidaySurcharge == null ? null : new BigDecimal(holidaySurcharge));
	}


	private ResourcePlanInput plan(OffsetDateTime equipmentEndsAt) {
		return new ResourcePlanInput(STARTS_AT.minusHours(3), equipmentEndsAt,
				Map.of(ApiTypes.StaffPosition.SERVER, 3), List.of(new EquipmentDemandInput(tents, 2)));
	}


	private UUID account(String phone, String role) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into accounts (id, phone, password_hash, display_name, status)
				values (?, ?, 'not-a-real-hash', 'ITBK', 'ACTIVE')
				""", id, phone);
		jdbc.update("insert into account_roles (account_id, role_id) select ?, id from roles where code = ?", id, role);
		return id;
	}


	private UUID dish(UUID category, String name, String price) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into dishes (id, category_id, name, standard_price, available)
				values (?, ?, ?, ?, true)
				""", id, category, name, new BigDecimal(price));
		return id;
	}


	private UUID equipmentType(String name, String basis, String rate, String reserve, int owned, int damaged) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into equipment_types (id, name, unit, basis, rate, reserve, minimum, compensation, owned, ready,
					in_use, damaged, active)
				values (?, ?, 'cái', ?, ?, ?, 0, 50000, ?, ?, 0, ?, true)
				""", id, name, basis, rate == null ? null : new BigDecimal(rate),
				reserve == null ? null : new BigDecimal(reserve), owned, owned - damaged, damaged);
		return id;
	}


	private void staff(String position, int count) {
		for (int index = 0; index < count; index++) {
			jdbc.update("""
					insert into staff (id, name, phone, type, position, status)
					values (?, ?, ?, 'PERMANENT', ?, 'ACTIVE')
					""", UUID.randomUUID(), "ITBK " + position + " " + index,
					"08%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000)), position);
		}
	}


	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}


	private static void signIn(UUID accountId) {
		SIGNED_IN.set(accountId);
	}

	static final AtomicReference<UUID> SIGNED_IN = new AtomicReference<>();

	@TestConfiguration
	static class TestAccount {
		@Bean
		CurrentAccount currentAccount() {
			return new CurrentAccount() {
				@Override
				public Optional<UUID> accountId() {
					return Optional.ofNullable(SIGNED_IN.get());
				}


				@Override
				public UUID requireAccountId() {
					return accountId().orElseThrow();
				}
			};
		}
	}

	@TestConfiguration
	static class FixedClock {
		@Bean
		Clock bookingTestClock() {
			return Clock.fixed(Instant.parse("2026-12-01T01:05:00Z"), ZoneOffset.UTC);
		}
	}
}
