package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import mastercookvn.mastercookvn.equipment.EquipmentOperations;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("integration-test")
@Import({BookingServiceIT.ActorConfiguration.class, BookingTestClock.class})
class ResourceCapacityConcurrencyIT {
	private static final UUID ACTOR = UUID.fromString("163b0e60-137f-4b26-b32c-90463bf997e5");

	private static final OffsetDateTime NOW = OffsetDateTime.parse("2027-01-02T01:00:00+07:00");

	private static final OffsetDateTime START = OffsetDateTime.parse("2027-01-12T11:00:00+07:00");

	@Autowired
	private ResourceAvailability resources;

	@Autowired
	private EquipmentOperations equipment;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private final List<UUID> orders = new ArrayList<>();

	private UUID customer;

	private UUID type;

	@BeforeEach
	void fixtures() {
		customer = UUID.randomUUID();
		type = UUID.randomUUID();
		jdbc.update("insert into customers(id, name, phone) values (?, 'Khách tranh chấp', ?)", customer,
				"09" + customer.toString().substring(0, 8));
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status)
				values (?, ?, 'not-a-login-hash', 'Tư vấn', 'ACTIVE')
				""", ACTOR, "09" + UUID.randomUUID().toString().substring(0, 8));
		jdbc.update("""
				insert into equipment_types(id, name, unit, basis, rate, reserve, minimum, compensation,
					owned, ready, in_use, damaged, active)
				values (?, 'Capacity race', 'Cái', 'SETUP_TABLE', 1, 0, 0, 15000, 10, 10, 0, 0, true)
				""", type);
	}


	@AfterEach
	void cleanOwnFixtures() {
		for (UUID order : orders) {
			var meals = jdbc.queryForList("select id from meals where order_id = ?", UUID.class, order);
			for (UUID meal : meals) {
				var issues = jdbc.queryForList("select id from equipment_issues where meal_id = ?", UUID.class, meal);
				for (UUID issue : issues) {
					jdbc.update(
							"delete from count_lines where count_report_id in (select id from count_reports where issue_id = ?)",
							issue);
					jdbc.update("delete from count_reports where issue_id = ?", issue);
					jdbc.update("delete from equipment_issue_lines where issue_id = ?", issue);
					jdbc.update("delete from equipment_issue_revisions where issue_id = ?", issue);
					jdbc.update("delete from equipment_issues where id = ?", issue);
				}
				jdbc.update("delete from equipment_reservations where meal_id = ?", meal);
				jdbc.update("delete from meal_compensation_prices where meal_id = ?", meal);
				jdbc.update("delete from staff_capacity_reservations where meal_id = ?", meal);
				for (var table : List.of("settlement_commands", "settlement_events", "meal_settlements")) {
					jdbc.update("delete from " + table + " where meal_id = ?", meal);
				}
				jdbc.update("delete from meals where id = ?", meal);
			}
			jdbc.update("delete from contracts where order_id = ?", order);
			jdbc.update("delete from orders where id = ?", order);
		}
		jdbc.update("delete from equipment_types where id = ?", type);
		jdbc.update("delete from accounts where id = ?", ACTOR);
		jdbc.update("delete from customers where id = ?", customer);
	}


	@Test
	void twoAcceptancesCannotOversell() throws Exception {
		Reservation first = reservation(START, 6);
		Reservation second = reservation(START, 6);
		var outcomes = race(() -> reserve(first), () -> reserve(second));
		assertThat(outcomes).containsExactlyInAnyOrder("RESERVED", "INSUFFICIENT");
		assertThat(jdbc.queryForObject("""
				select sum(quantity) from equipment_reservations where equipment_type_id = ?
				and status = 'TEMPORARY'
				""", Integer.class, type)).isEqualTo(6);
		assertThat(jdbc.queryForObject("select count(*) from equipment_reservations where equipment_type_id = ?",
				Integer.class, type)).isEqualTo(1);
	}


	@Test
	void capacityDropAndAcceptanceSerialize() throws Exception {
		Reservation candidate = reservation(START, 6);
		Reservation serving = reservation(NOW.minusDays(1), 6);
		jdbc.update("update contracts set status = 'ACTIVE' where id = ?", serving.contract());
		jdbc.update("update meals set status = 'PREPARING' where id = ?", serving.meal());
		jdbc.update("""
				insert into equipment_reservations(id, meal_id, equipment_type_id, quantity, starts_at, ends_at,
					status, issued)
				values (?, ?, ?, 6, ?, ?, 'CONFIRMED', false)
				""", UUID.randomUUID(), serving.meal(), type, NOW.minusDays(1), NOW.minusHours(1));
		jdbc.update("""
				insert into meal_compensation_prices(meal_id, equipment_type_id, name_snapshot, unit_price_snapshot)
				values (?, ?, 'Capacity race', 15000)
				""", serving.meal(), type);
		var draft = equipment.draft(serving.meal(), new IssueInput(List.of(new IssueLineInput(type, 6))));
		var issued = equipment.issue(draft.id(), UUID.randomUUID());
		jdbc.update("update meals set status = 'AWAITING_COUNT' where id = ?", serving.meal());
		UUID line = issued.lines().getFirst().id();
		var outcomes = race(() -> reserve(candidate), () -> {
			equipment.count(issued.id(), UUID.randomUUID(),
					new CountInput(NOW, true, List.of(new CountLineInput(line, 0, 0, 6, 0, "Mất thực tế"))));
			return "COUNTED";
		});
		assertThat(outcomes.get(1)).isEqualTo("COUNTED");
		assertThat(outcomes.getFirst()).isIn("RESERVED", "INSUFFICIENT");
		assertThat(jdbc.queryForObject("select owned from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(4);
		Integer held = jdbc.queryForObject("""
				select coalesce(sum(quantity), 0) from equipment_reservations where meal_id = ? and status = 'TEMPORARY'
				""", Integer.class, candidate.meal());
		assertThat(held).isEqualTo(outcomes.getFirst().equals("RESERVED") ? 6 : 0);
		var remaining = new TransactionTemplate(transactionManager).execute(status -> jdbc.queryForObject(
				"select ready + in_use + damaged = owned from equipment_types where id = ?", Boolean.class, type));
		assertThat(remaining).isTrue();
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("consultant",
				"unused", AuthorityUtils.createAuthorityList("ROLE_CONSULTANT")));
		try {
			var availability = resources.check(candidate.order());
			assertThat(availability.sufficient()).isFalse();
			assertThat(availability.meals().getFirst().equipment().stream()
					.filter(item -> item.equipmentTypeId().equals(type)).findFirst().orElseThrow().shortage())
					.isEqualTo(2);
			assertThat(reserve(candidate)).isEqualTo("INSUFFICIENT");
			assertThat(jdbc.queryForObject("""
					select coalesce(sum(quantity), 0) from equipment_reservations
					where meal_id = ? and status = 'TEMPORARY'
					""", Integer.class, candidate.meal())).isEqualTo(held);
		} finally {
			SecurityContextHolder.clearContext();
		}
	}


	private String reserve(Reservation reservation) {
		try {
			new TransactionTemplate(transactionManager).executeWithoutResult(
					status -> resources.reserve(reservation.order(), reservation.contract(), NOW.plusHours(24)));
			return "RESERVED";
		} catch (BookingConflictException insufficient) {
			assertThat(insufficient.getMessage()).contains("Không đủ");
			return "INSUFFICIENT";
		}
	}


	private static List<String> race(Callable<String> first, Callable<String> second) throws Exception {
		var ready = new CountDownLatch(2);
		var start = new CountDownLatch(1);
		try (var workers = Executors.newFixedThreadPool(2)) {
			var futures = List.of(first, second).stream().map(command -> workers.submit(() -> {
				ready.countDown();
				if (!start.await(10, TimeUnit.SECONDS)) {
					throw new IllegalStateException("Race start timed out");
				}
				return command.call();
			})).toList();
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			return List.of(futures.getFirst().get(20, TimeUnit.SECONDS), futures.getLast().get(20, TimeUnit.SECONDS));
		}
	}


	private Reservation reservation(OffsetDateTime start, int tables) {
		UUID order = UUID.randomUUID();
		UUID meal = UUID.randomUUID();
		UUID contract = UUID.randomUUID();
		orders.add(order);
		jdbc.update("""
				insert into orders(id, code, customer_id, created_by_id, channel, status, created_at)
				values (?, ?, ?, ?, 'ONLINE', 'PENDING', ?)
				""", order, "Capacity-" + order, customer, ACTOR, NOW);
		jdbc.update("""
				insert into meals(id, order_id, event_type, address, starts_at, ends_at, equipment_starts_at,
					equipment_ends_at, original_serving_tables, serving_tables, setup_tables, setup_chairs, status)
				values (?, ?, 'Tiệc', 'Địa điểm', ?, ?, ?, ?, ?, ?, ?, 10, 'PLANNED')
				""", meal, order, start, start.plusHours(3), start.minusHours(1), start.plusHours(15), tables, tables,
				tables);
		jdbc.update(
				"""
						insert into contracts(id, number, order_id, content_snapshot, total_value, issued_at, deposit_deadline, status)
						values (?, ?, ?, '{}', 0, ?, ?, 'AWAITING_CONFIRMATION_AND_DEPOSIT')
						""",
				contract, "Capacity-" + contract, order, NOW, NOW.plusHours(24));
		return new Reservation(order, meal, contract);
	}

	private record Reservation(UUID order, UUID meal, UUID contract) {
	}
}
