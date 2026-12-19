package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.persistence.DomainTypes;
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
class ResourceAvailabilityIT {
	private static final UUID ACTOR = UUID.fromString("163b0e60-137f-4b26-b32c-90463bf997e5");

	private static final OffsetDateTime START = OffsetDateTime.parse("2027-01-12T11:00:00+07:00");

	private static final OffsetDateTime NOW = OffsetDateTime.parse("2027-01-02T01:00:00+07:00");

	@Autowired
	private BookingService bookings;

	@Autowired
	private ResourceAvailability resources;

	@Autowired
	private EntityManager entities;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID customer;

	private EquipmentType type;

	@BeforeEach
	void fixtures() {
		var profile = new Customer();
		profile.setName("Khách năng lực");
		profile.setPhone("0900789011");
		entities.persist(profile);
		entities.flush();
		customer = profile.getId();
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status, customer_id)
				values (?, '0900789011', 'not-a-login-hash', 'Khách', 'ACTIVE', ?)
				""", ACTOR, customer);
		type = new EquipmentType();
		type.setName("Capacity-" + UUID.randomUUID());
		type.setUnit("Cái");
		type.setBasis(DomainTypes.EquipmentBasis.SETUP_TABLE);
		type.setRate(BigDecimal.ONE);
		type.setReserve(BigDecimal.ZERO);
		type.setCompensation(BigDecimal.ZERO);
		type.setActive(true);
		type.setOwned(10);
		type.setReady(10);
		entities.persist(type);
		entities.flush();
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("consultant",
				"unused", AuthorityUtils.createAuthorityList("ROLE_CONSULTANT")));
	}


	@AfterEach
	void clearSecurity() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void overlapWithinOneOrderCountsBothMeals() {
		UUID order = order();
		meal(order, START, 6);
		meal(order, START.plusHours(1), 6);
		var result = bookings.availability(order);
		assertThat(result.sufficient()).isFalse();
		assertThat(result.meals()).allSatisfy(view -> {
			var equipment = view.equipment().stream().filter(item -> item.equipmentTypeId().equals(type.getId()))
					.findFirst().orElseThrow();
			assertThat(equipment.required()).isEqualTo(6);
			assertThat(equipment.shortage()).isEqualTo(2);
		});
		assertThat(jdbc.queryForObject("select count(*) from equipment_reservations", Integer.class)).isZero();
	}


	@Test
	void nullReserveUsesTenPercentButZeroDoesNot() {
		UUID order = order();
		meal(order, START, 10);
		type.setReserve(null);
		entities.flush();
		assertThat(equipment(order).required()).isEqualTo(11);
		type.setReserve(BigDecimal.ZERO);
		entities.flush();
		assertThat(equipment(order).required()).isEqualTo(10);
	}


	@Test
	void personBasisUsesServingTablesTimesTen() {
		type.setBasis(DomainTypes.EquipmentBasis.PERSON);
		type.setOwned(200);
		type.setReady(200);
		UUID order = order();
		meal(order, START, 10);
		entities.flush();
		assertThat(equipment(order).required()).isEqualTo(100);
	}


	@Test
	void belowMinimumWarnsButShortageBlocks() {
		type.setMinimum(11);
		UUID order = order();
		meal(order, START, 2);
		entities.flush();
		var enough = bookings.availability(order);
		assertThat(enough.sufficient()).isTrue();
		assertThat(equipment(order).belowMinimum()).isTrue();
		assertThat(enough.warnings()).isNotEmpty();
		type.setOwned(1);
		type.setReady(1);
		entities.flush();
		assertThat(bookings.availability(order).sufficient()).isFalse();
	}


	@Test
	void issuedStockNotDeductedTwiceFromFutureCapacity() {
		type.setReady(4);
		type.setInUse(6);
		entities.flush();
		UUID occupied = order();
		UUID occupiedMeal = meal(occupied, START, 6);
		hold(occupiedMeal, 6, NOW.plusHours(24), true);
		UUID candidate = order();
		meal(candidate, START, 4);
		var result = equipment(candidate);
		assertThat(result.usableOwned()).isEqualTo(10);
		assertThat(result.overlappingReserved()).isEqualTo(6);
		assertThat(result.shortage()).isZero();
	}


	@Test
	void expiredHoldsDisappearWithoutScheduler() {
		UUID occupied = order();
		UUID occupiedMeal = meal(occupied, START, 10);
		UUID contract = contract(occupied, NOW);
		jdbc.update("update orders set status = 'ACCEPTED' where id = ?", occupied);
		hold(occupiedMeal, 10, NOW, false);
		UUID candidate = order();
		meal(candidate, START, 10);
		assertThat(bookings.availability(candidate).sufficient()).isTrue();
		assertThat(jdbc.queryForObject("select status from contracts where id = ?", String.class, contract))
				.isEqualTo("EXPIRED");
		assertThat(jdbc.queryForObject("select status from orders where id = ?", String.class, occupied))
				.isEqualTo("EXPIRED");
		assertThat(jdbc.queryForObject("select status from equipment_reservations where meal_id = ?", String.class,
				occupiedMeal)).isEqualTo("RELEASED");
	}


	@Test
	void unnamedStaffDemandConsumesCapacity() {
		staff();
		UUID order = order();
		UUID first = meal(order, START, 1);
		UUID second = meal(order, START.plusHours(1), 1);
		planStaff(first);
		planStaff(second);
		assertThat(bookings.availability(order).sufficient()).isFalse();
	}


	@Test
	void namedAssignmentsDoNotDoubleConsumeTheirMealPlan() {
		UUID person = staff();
		UUID order = order();
		UUID target = meal(order, START, 1);
		planStaff(target);
		jdbc.update(
				"""
						insert into staff_assignments(id, meal_id, staff_id, position, task, starts_at, ends_at, status, assigned_by_id)
						values (?, ?, ?, 'SERVER', 'Phục vụ', ?, ?, 'ASSIGNED', ?)
						""",
				UUID.randomUUID(), target, person, START.minusHours(3), START.plusHours(3), ACTOR);
		assertThat(bookings.availability(order).sufficient()).isTrue();
	}


	@Test
	void restAndVietnamDayHoursApplyToUnnamedPlans() {
		staff();
		UUID order = order();
		UUID first = meal(order, START, 1);
		UUID second = meal(order, START.plusHours(7), 1);
		planStaff(first);
		planStaff(second);
		assertThat(bookings.availability(order).sufficient()).isFalse();
	}


	@Test
	void unnamedHoldFromAnotherOrderConsumesCapacity() {
		staff();
		UUID heldOrder = order();
		UUID heldMeal = meal(heldOrder, START, 1);
		planStaff(heldMeal);
		UUID contract = contract(heldOrder, NOW.plusHours(24));
		resources.reserve(heldOrder, contract, NOW.plusHours(24));
		UUID candidate = order();
		UUID candidateMeal = meal(candidate, START, 1);
		planStaff(candidateMeal);
		var result = bookings.availability(candidate);
		assertThat(result.sufficient()).isFalse();
		assertThat(result.meals().getFirst().staff()).anySatisfy(item -> {
			assertThat(item.position()).isEqualTo(mastercookvn.mastercookvn.api.ApiTypes.StaffPosition.SERVER);
			assertThat(item.shortage()).isEqualTo(1);
		});
		assertThat(jdbc.queryForObject("select quantity from staff_capacity_reservations where meal_id = ?",
				Integer.class, heldMeal)).isEqualTo(1);
	}


	@Test
	void overnightShiftUsesEachVietnamCalendarDayRatherThanTotalDuration() {
		staff();
		UUID order = order();
		OffsetDateTime start = OffsetDateTime.parse("2027-01-12T23:00:00+07:00");
		UUID target = meal(order, start, 1);
		jdbc.update("update meals set ends_at = ?, equipment_ends_at = ? where id = ?", start.plusHours(11),
				start.plusHours(23), target);
		planStaff(target);
		assertThat(bookings.availability(order).sufficient()).isTrue();
	}


	@Test
	void inactiveManualEquipmentCannotBeSilentlyOmitted() {
		type.setBasis(DomainTypes.EquipmentBasis.MANUAL);
		type.setActive(false);
		entities.flush();
		UUID order = order();
		UUID target = meal(order, START, 1);
		jdbc.update("insert into meal_manual_equipment(meal_id, equipment_type_id, quantity) values (?, ?, 2)", target,
				type.getId());
		assertThatThrownBy(() -> bookings.availability(order)).isInstanceOf(BookingConflictException.class);
	}


	@Test
	void acceptedHoldKeepsItsQuantityWhenCatalogDemandChanges() {
		UUID order = order();
		UUID target = meal(order, START, 1);
		hold(target, 6, NOW.plusHours(24), false);
		jdbc.update("update orders set status = 'ACCEPTED' where id = ?", order);
		type.setRate(new BigDecimal("100"));
		type.setActive(false);
		entities.flush();
		assertThat(equipment(order).required()).isEqualTo(6);
	}


	@Test
	void staffDemandAboveRosterSizeReturnsShortageWithoutExpandingEveryUnit() {
		staff();
		UUID order = order();
		UUID target = meal(order, START, 1);
		jdbc.update("insert into meal_planned_staff(meal_id, position, quantity) values (?, 'SERVER', 10000)", target);
		var result = bookings.availability(order);
		assertThat(result.sufficient()).isFalse();
		assertThat(result.meals().getFirst().staff()).anySatisfy(item -> {
			assertThat(item.position()).isEqualTo(mastercookvn.mastercookvn.api.ApiTypes.StaffPosition.SERVER);
			assertThat(item.shortage()).isEqualTo(9999);
		});
	}


	private BookingDtos.EquipmentAvailability equipment(UUID order) {
		return bookings.availability(order).meals().getFirst().equipment().stream()
				.filter(item -> item.equipmentTypeId().equals(type.getId())).findFirst().orElseThrow();
	}


	private UUID order() {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into orders(id, code, customer_id, created_by_id, channel, status, created_at)
				values (?, ?, ?, ?, 'ONLINE', 'PENDING', ?)
				""", id, "Capacity-" + id, customer, ACTOR, NOW);
		return id;
	}


	private UUID meal(UUID order, OffsetDateTime start, int tables) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into meals(id, order_id, event_type, address, starts_at, ends_at, equipment_starts_at,
					equipment_ends_at, original_serving_tables, serving_tables, setup_tables, setup_chairs, status)
				values (?, ?, 'Tiệc', 'Địa điểm', ?, ?, ?, ?, ?, ?, ?, 10, 'PLANNED')
				""", id, order, start, start.plusHours(3), start.minusHours(1), start.plusHours(15), tables, tables,
				tables);
		return id;
	}


	private void hold(UUID meal, int quantity, OffsetDateTime expires, boolean issued) {
		jdbc.update("""
				insert into equipment_reservations(id, meal_id, equipment_type_id, quantity, starts_at, ends_at,
					status, temporary_expires_at, issued)
				values (?, ?, ?, ?, ?, ?, 'TEMPORARY', ?, ?)
				""", UUID.randomUUID(), meal, type.getId(), quantity, START.minusHours(1), START.plusHours(15), expires,
				issued);
	}


	private UUID contract(UUID order, OffsetDateTime expires) {
		UUID id = UUID.randomUUID();
		jdbc.update(
				"""
						insert into contracts(id, number, order_id, content_snapshot, total_value, issued_at, deposit_deadline, status)
						values (?, ?, ?, '{}', 0, ?, ?, 'AWAITING_CONFIRMATION_AND_DEPOSIT')
						""",
				id, "Capacity-" + id, order, NOW.minusHours(1), expires);
		return id;
	}


	private UUID staff() {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into staff(id, name, phone, type, position, status)
				values (?, 'Nhân sự', ?, 'PERMANENT', 'SERVER', 'ACTIVE')
				""", id, "0" + Math.abs(id.hashCode()));
		return id;
	}


	private void planStaff(UUID meal) {
		jdbc.update("insert into meal_planned_staff(meal_id, position, quantity) values (?, 'SERVER', 1)", meal);
	}
}
