package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishCategory;
import mastercookvn.mastercookvn.api.ApiTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Import({BookingServiceIT.ActorConfiguration.class, BookingTestClock.class})
@Transactional
class SurveyServiceIT {
	private static final UUID ACTOR = UUID.fromString("163b0e60-137f-4b26-b32c-90463bf997e5");

	@Autowired
	private BookingService bookings;

	@Autowired
	private EntityManager entities;

	@Autowired
	private JdbcTemplate jdbc;

	private OrderView order;

	@BeforeEach
	void prepareOrder() {
		var customer = new Customer();
		customer.setName("Khách khảo sát");
		customer.setPhone("0900789011");
		entities.persist(customer);
		entities.flush();
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status, customer_id)
				values (?, '0900789011', 'not-a-login-hash', 'Khách', 'ACTIVE', ?)
				""", ACTOR, customer.getId());
		var category = new DishCategory();
		category.setName("Survey-" + UUID.randomUUID());
		category.setActive(true);
		entities.persist(category);
		var dish = new Dish();
		dish.setCategory(category);
		dish.setName("Món khảo sát");
		dish.setAvailable(true);
		dish.setStandardPrice(new BigDecimal("100000"));
		entities.persist(dish);
		entities.flush();
		role("CUSTOMER");
		var meal = MealInput.builder().eventType("Tiệc nhà").address("Địa điểm")
				.startsAt(OffsetDateTime.parse("2027-01-12T11:00:00+07:00"))
				.endsAt(OffsetDateTime.parse("2027-01-12T14:00:00+07:00")).servingTables(1).setupTables(1)
				.setupChairs(10).dishIds(List.of(dish.getId())).services(List.of()).build();
		order = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(meal, meal)));
		role("CONSULTANT");
	}


	@AfterEach
	void clearRole() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void surveyIsPerMeal() {
		var meal = order.meals().getFirst();
		var survey = bookings.survey(meal.id(), survey("25"));
		entities.flush();
		entities.clear();
		assertThat(survey.deliveryFee()).isEqualByComparingTo("225000");
		assertThat(survey.recordedById()).isEqualTo(ACTOR);
		assertThat(survey.recordedAt()).isEqualTo(OffsetDateTime.parse("2027-01-02T01:00:00+07:00"));
		var reloaded = bookings.meal(meal.id());
		assertThat(reloaded.survey().answers()).containsExactly(new SurveyAnswerInput(0, "Điện", "Có"));
		assertThat(reloaded.price().total()).isEqualByComparingTo("325000");
		assertThat(bookings.meal(order.meals().get(1).id()).survey()).isNull();
		assertThat(bookings.meal(order.meals().get(1).id()).price().total()).isEqualByComparingTo("100000");
		var changed = bookings.survey(meal.id(), survey("10"));
		assertThat(changed.id()).isEqualTo(survey.id());
		assertThat(bookings.meal(meal.id()).price().total()).isEqualByComparingTo("100000");
		assertThat(
				jdbc.queryForObject("select count(*) from survey_answers where survey_id = ?", Long.class, survey.id()))
				.isEqualTo(1);
	}


	@Test
	void surveyAfterAcceptanceRejected() {
		var managed = entities.find(Order.class, order.id());
		managed.setStatus(mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus.ACCEPTED);
		entities.flush();
		assertThatThrownBy(() -> bookings.survey(order.meals().getFirst().id(), survey("25")))
				.isInstanceOf(BookingConflictException.class);
		assertThat(jdbc.queryForObject("select count(*) from site_surveys", Long.class)).isZero();
	}


	@Test
	void distanceNeverBlockedByReferenceRadius() {
		var view = bookings.survey(order.meals().getFirst().id(), survey("100"));
		assertThat(view.deliveryFee()).isEqualByComparingTo("1350000");
	}


	@Test
	void equipmentWindowIncludesCleaningBuffer() {
		var meal = order.meals().getFirst();
		var bad = new ResourcePlanInput(meal.startsAt().minusHours(1), meal.endsAt().plusHours(11), Map.of(),
				List.of());
		assertThatThrownBy(() -> bookings.resourcePlan(meal.id(), bad)).isInstanceOf(InvalidBookingException.class);
		var good = new ResourcePlanInput(meal.startsAt().minusHours(1), meal.endsAt().plusHours(12),
				Map.of(ApiTypes.StaffPosition.SERVER, 3), List.of());
		var view = bookings.resourcePlan(meal.id(), good);
		assertThat(view.equipmentEndsAt()).isEqualTo(meal.endsAt().plusHours(12));
		assertThat(view.plannedStaffByPosition()).containsEntry(ApiTypes.StaffPosition.SERVER, 3);
		entities.flush();
		entities.clear();
		assertThat(bookings.meal(meal.id()).equipmentStartsAt()).isEqualTo(good.equipmentStartsAt());
	}


	@Test
	void resourcePlanDoesNotReserveCapacity() {
		var meal = order.meals().getFirst();
		var before = jdbc.queryForObject("select count(*) from equipment_reservations", Long.class);
		bookings.resourcePlan(meal.id(),
				new ResourcePlanInput(meal.startsAt(), meal.endsAt().plusHours(12), Map.of(), List.of()));
		entities.flush();
		assertThat(jdbc.queryForObject("select count(*) from equipment_reservations", Long.class)).isEqualTo(before);
		assertThat(jdbc.queryForObject("select count(*) from staff_assignments", Long.class)).isZero();
		assertThat(bookings.order(order.id()).contractId()).isNull();
	}


	@Test
	void duplicatesAndUnauthorizedChangesAreRejected() {
		var meal = order.meals().getFirst();
		var duplicate = new SurveyInput(BigDecimal.ONE, null,
				List.of(new SurveyAnswerInput(0, "Điện", "Có"), new SurveyAnswerInput(0, "Nước", "Có")),
				BigDecimal.ZERO, null);
		assertThatThrownBy(() -> bookings.survey(meal.id(), duplicate)).isInstanceOf(InvalidBookingException.class);
		role("CUSTOMER");
		assertThatThrownBy(() -> bookings.survey(meal.id(), survey("25")))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
	}


	@Test
	void manualDemandIsPersistedWithoutChangingStockAndCannotBeDuplicated() {
		var type = new mastercookvn.mastercookvn.equipment.EquipmentType();
		type.setName("Dụng cụ cồng kềnh");
		type.setUnit("bộ");
		type.setBasis(mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis.MANUAL);
		type.setRate(BigDecimal.ZERO);
		type.setCompensation(BigDecimal.ZERO);
		type.setOwned(5);
		type.setReady(5);
		type.setActive(true);
		entities.persist(type);
		entities.flush();
		var meal = order.meals().getFirst();
		var demand = new EquipmentDemandInput(type.getId(), 2);
		var bad = new ResourcePlanInput(meal.startsAt(), meal.endsAt().plusHours(12), Map.of(),
				List.of(demand, demand));
		assertThatThrownBy(() -> bookings.resourcePlan(meal.id(), bad)).isInstanceOf(InvalidBookingException.class);
		var plan = new ResourcePlanInput(meal.startsAt(), meal.endsAt().plusHours(12), Map.of(), List.of(demand));
		bookings.resourcePlan(meal.id(), plan);
		entities.flush();
		entities.clear();
		assertThat(bookings.meal(meal.id()).manualEquipment()).containsExactly(demand);
		assertThat(jdbc.queryForObject("select ready from equipment_types where id = ?", Integer.class, type.getId()))
				.isEqualTo(5);
		bookings.resourcePlan(meal.id(),
				new ResourcePlanInput(meal.startsAt(), meal.endsAt().plusHours(12), Map.of(), List.of()));
		entities.flush();
		entities.clear();
		assertThat(bookings.meal(meal.id()).manualEquipment()).isEmpty();
	}


	@Test
	void surchargeReplacesThePreviousAgreementAndKeepsSubmittedDishPrices() {
		var meal = order.meals().getFirst();
		jdbc.update("update dishes set standard_price = 900000 where id = ?", meal.dishes().getFirst().dishId());
		var request = new SurveyInput(new BigDecimal("25"), null, List.of(new SurveyAnswerInput(0, "Điện", "Có")),
				new BigDecimal("50000"), "Phụ thu tầng cao");
		bookings.survey(meal.id(), request);
		assertThat(bookings.meal(meal.id()).price().total()).isEqualByComparingTo("375000");
		bookings.survey(meal.id(), request);
		assertThat(bookings.meal(meal.id()).price().total()).isEqualByComparingTo("375000");
		assertThat(bookings.meal(meal.id()).price().surchargeReason()).isEqualTo("Phụ thu tầng cao");
		assertThat(jdbc.queryForObject("select agreed_surcharge from site_surveys where meal_id = ?", BigDecimal.class,
				meal.id())).isEqualByComparingTo("50000");
	}


	@Test
	void editingATetSurveyRoundTripsOnlyTheAgreedSurcharge() {
		var date = OffsetDateTime.parse("2027-02-06T11:00:00+07:00");
		var input = MealInput.builder().eventType("Tiệc Tết").address("Địa điểm").startsAt(date)
				.endsAt(date.plusHours(3)).servingTables(1).setupTables(1).setupChairs(10)
				.dishIds(List.of(order.meals().getFirst().dishes().getFirst().dishId())).services(List.of()).build();
		role("CUSTOMER");
		var meal = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(input))).meals()
				.getFirst();
		assertThat(meal.price().surcharge()).isEqualByComparingTo("20000");
		assertThat(meal.survey()).isNull();
		role("CONSULTANT");
		var request = new SurveyInput(BigDecimal.TEN, null, List.of(new SurveyAnswerInput(0, "Điện", "Có")),
				new BigDecimal("5000"), "Phụ thu tầng cao");
		bookings.survey(meal.id(), request);
		entities.flush();
		entities.clear();
		var loaded = bookings.meal(meal.id());
		var survey = tools.jackson.databind.json.JsonMapper.builder().build().valueToTree(loaded.survey());
		assertThat(survey.path("agreedSurcharge").asInt()).isEqualTo(5000);
		assertThat(survey.path("surchargeReason").asString()).isEqualTo("Phụ thu tầng cao");
		assertThat(loaded.price().surcharge()).isEqualByComparingTo("25000");
		bookings.survey(meal.id(), new SurveyInput(request.distanceKm(), request.notes(), request.answers(),
				survey.path("agreedSurcharge").decimalValue(), survey.path("surchargeReason").asString()));
		assertThat(bookings.meal(meal.id()).price().total()).isEqualByComparingTo("125000");
	}


	private static SurveyInput survey(String distance) {
		return new SurveyInput(new BigDecimal(distance), "Hiện trường", List.of(new SurveyAnswerInput(0, "Điện", "Có")),
				BigDecimal.ZERO, null);
	}


	private static void role(String role) {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ACTOR, "unused",
				AuthorityUtils.createAuthorityList("ROLE_" + role)));
	}
}
