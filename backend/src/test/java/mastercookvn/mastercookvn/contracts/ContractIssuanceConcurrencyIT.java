package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import mastercookvn.mastercookvn.booking.BookingService;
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

@SpringBootTest
@ActiveProfiles("integration-test")
@Import(ContractIssuanceIT.Configuration.class)
class ContractIssuanceConcurrencyIT {
	private static final UUID ACTOR = UUID.fromString("353355bc-31d2-4556-a618-3e8f65827657");

	@Autowired
	private BookingService bookings;

	@Autowired
	private ContractService contracts;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID category;

	private UUID dish;

	private UUID equipment;

	private UUID order;

	@BeforeEach
	void prepare() {
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status)
				values (?, '0900567891', 'not-a-login-hash', 'Tư vấn', 'ACTIVE')
				""", ACTOR);
		category = UUID.randomUUID();
		dish = UUID.randomUUID();
		equipment = UUID.randomUUID();
		jdbc.update("insert into dish_categories(id, name, sort_order, active) values (?, ?, 0, true)", category,
				"Issue-" + category);
		jdbc.update("""
				insert into dishes(id, category_id, name, standard_price, available) values (?, ?, 'Món', 100000, true)
				""", dish, category);
		jdbc.update("""
				insert into equipment_types(id, name, unit, basis, rate, reserve, minimum, compensation,
					owned, ready, in_use, damaged, active)
				values (?, 'Dụng cụ', 'cái', 'MANUAL', 1, 0, 0, 15000, 4, 4, 0, 0, true)
				""", equipment);
		role();
		var meal = MealInput.builder().eventType("Tiệc").address("Địa điểm")
				.startsAt(OffsetDateTime.parse("2027-01-12T11:00:00+07:00"))
				.endsAt(OffsetDateTime.parse("2027-01-12T14:00:00+07:00")).servingTables(1).setupTables(1)
				.setupChairs(10).dishIds(List.of(dish)).services(List.of()).build();
		var created = bookings.createOnBehalf(UUID.randomUUID(),
				new OnBehalfOrderInput("Khách race", "0900567892", null, null, null, List.of(meal, meal)));
		order = created.id();
		for (var item : created.meals()) {
			bookings.survey(item.id(), new SurveyInput(BigDecimal.ZERO, null,
					List.of(new SurveyAnswerInput(0, "Điện", "Có")), BigDecimal.ZERO, null));
			bookings.resourcePlan(item.id(), new ResourcePlanInput(item.startsAt(), item.endsAt().plusHours(12),
					Map.of(), List.of(new EquipmentDemandInput(equipment, 2))));
		}
		SecurityContextHolder.clearContext();
	}


	@AfterEach
	void clean() {
		SecurityContextHolder.clearContext();
		if (order != null) {
			jdbc.update("delete from contract_issuance_requests where order_id = ?", order);
			jdbc.update("delete from booking_requests where order_id = ?", order);
			jdbc.update(
					"delete from survey_answers where survey_id in (select id from site_surveys where meal_id in (select id from meals where order_id = ?))",
					order);
			for (var table : List.of("order_short_menu_warnings", "equipment_reservations",
					"staff_capacity_reservations", "meal_compensation_prices", "meal_planned_staff",
					"meal_manual_equipment", "site_surveys", "meal_prices", "meal_dishes", "meal_services")) {
				jdbc.update("delete from " + table + " where meal_id in (select id from meals where order_id = ?)",
						order);
			}
			jdbc.update("delete from contracts where order_id = ?", order);
			jdbc.update("delete from meals where order_id = ?", order);
			jdbc.update("delete from orders where id = ?", order);
		}
		jdbc.update("delete from customers where phone = '0900567892'");
		jdbc.update("delete from dishes where id = ?", dish);
		jdbc.update("delete from dish_categories where id = ?", category);
		jdbc.update("delete from equipment_types where id = ?", equipment);
		jdbc.update("delete from accounts where id = ?", ACTOR);
	}


	@Test
	void concurrentReplayCreatesOneSnapshot() throws Exception {
		var ready = new CountDownLatch(2);
		var go = new CountDownLatch(1);
		var key = UUID.randomUUID();
		try (var workers = Executors.newFixedThreadPool(2)) {
			java.util.concurrent.Callable<UUID> action = () -> {
				role();
				try {
					ready.countDown();
					assertThat(go.await(10, TimeUnit.SECONDS)).isTrue();
					return contracts.issue(order, key, new ContractDtos.IssueContractInput("Điều khoản", List.of()))
							.id();
				} finally {
					SecurityContextHolder.clearContext();
				}
			};
			var first = workers.submit(action);
			var second = workers.submit(action);
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			go.countDown();
			assertThat(first.get(30, TimeUnit.SECONDS)).isEqualTo(second.get(30, TimeUnit.SECONDS));
		}
		assertThat(jdbc.queryForObject("select count(*) from contracts where order_id = ?", Long.class, order))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject(
				"select count(*) from contract_issuance_requests where order_id = ? and contract_id is not null",
				Long.class, order)).isEqualTo(1);
		assertThat(jdbc.queryForObject("select sum(quantity) from equipment_reservations where equipment_type_id = ?",
				Long.class, equipment)).isEqualTo(4);
	}


	private static void role() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("actor", "n/a",
				AuthorityUtils.createAuthorityList("ROLE_CONSULTANT")));
	}
}
