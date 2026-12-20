package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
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

@SpringBootTest
@ActiveProfiles("integration-test")
@Import(EquipmentConcurrencyIT.TestAccount.class)
class EquipmentConcurrencyIT {
	private static final UUID ACTOR = UUID.randomUUID();

	@TestConfiguration
	static class TestAccount {
		@Bean
		CurrentAccount currentAccount() {
			return new CurrentAccount() {
				@Override
				public Optional<UUID> accountId() {
					return Optional.of(ACTOR);
				}


				@Override
				public UUID requireAccountId() {
					return ACTOR;
				}
			};
		}
	}

	@Autowired
	private EquipmentOperations equipment;

	@Autowired
	private JdbcTemplate jdbc;

	private final UUID type = UUID.randomUUID();

	private final UUID customer = UUID.randomUUID();

	private final UUID order = UUID.randomUUID();

	private final List<UUID> meals = new ArrayList<>();

	@BeforeEach
	void createOwnedFixtures() {
		jdbc.update(
				"insert into accounts(id, phone, password_hash, display_name, status) values (?, ?, 'x', 'IT equipment race', 'ACTIVE')",
				ACTOR, "09" + ACTOR.toString().substring(0, 8));
		jdbc.update("insert into customers(id, name, phone) values (?, 'IT equipment race', ?)", customer,
				"08" + customer.toString().substring(0, 8));
		jdbc.update(
				"insert into orders(id, code, customer_id, created_by_id, channel, status, created_at) values (?, ?, ?, ?, 'ONLINE', 'ACCEPTED', now())",
				order, "IT-" + order, customer, ACTOR);
		jdbc.update(
				"insert into contracts(id, number, order_id, content_snapshot, total_value, issued_at, deposit_deadline, status) values (?, ?, ?, '{}', 1000, now(), now() + interval '1 day', 'ACTIVE')",
				UUID.randomUUID(), "HD-" + order, order);
		jdbc.update(
				"""
						insert into equipment_types(id, name, unit, basis, rate, reserve, minimum, compensation, owned, ready, in_use, damaged, active)
						values (?, ?, 'cái', 'SETUP_TABLE', 1, 0, 0, 15000, 10, 10, 0, 0, true)
						""",
				type, "IT equipment race " + type);
	}


	@AfterEach
	void removeOnlyOwnedFixtures() {
		for (UUID meal : meals) {
			jdbc.update(
					"delete from equipment_issue_lines where issue_id in (select id from equipment_issues where meal_id = ?)",
					meal);
			jdbc.update(
					"delete from equipment_issue_revisions where issue_id in (select id from equipment_issues where meal_id = ?)",
					meal);
			jdbc.update("delete from equipment_issues where meal_id = ?", meal);
			jdbc.update("delete from equipment_reservations where meal_id = ?", meal);
			for (var table : List.of("settlement_commands", "settlement_events", "meal_settlements")) {
				jdbc.update("delete from " + table + " where meal_id = ?", meal);
			}
			jdbc.update("delete from meals where id = ?", meal);
		}
		jdbc.update("delete from contracts where order_id = ?", order);
		jdbc.update("delete from orders where id = ?", order);
		jdbc.update("delete from customers where id = ?", customer);
		jdbc.update("delete from equipment_types where id = ?", type);
		jdbc.update("delete from accounts where id = ?", ACTOR);
	}


	@Test
	void twoIssuesCannotOversellReadyStock() throws Exception {
		OffsetDateTime firstWindow = OffsetDateTime.now().plusDays(1);
		UUID first = draft(firstWindow);
		UUID second = draft(firstWindow.plusDays(3));
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try (var executor = Executors.newFixedThreadPool(2)) {
			var outcomes = List.of(first, second).stream().map(issue -> executor.submit(() -> {
				ready.countDown();
				assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
				try {
					equipment.issue(issue, UUID.randomUUID());
					return "ISSUED";
				} catch (InsufficientEquipmentException expected) {
					return "INSUFFICIENT_EQUIPMENT";
				}
			})).toList();
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			assertThat(List.of(outcomes.getFirst().get(20, TimeUnit.SECONDS),
					outcomes.getLast().get(20, TimeUnit.SECONDS)))
					.containsExactlyInAnyOrder("ISSUED", "INSUFFICIENT_EQUIPMENT");
		} finally {
			start.countDown();
		}
		assertThat(jdbc.queryForMap("select owned, ready, in_use, damaged from equipment_types where id = ?", type))
				.containsEntry("owned", 10).containsEntry("ready", 0).containsEntry("in_use", 10)
				.containsEntry("damaged", 0);
		assertThat(jdbc.queryForList("select status from equipment_issues where meal_id in (?, ?)", String.class,
				meals.getFirst(), meals.getLast())).containsExactlyInAnyOrder("ISSUED", "DRAFT");
		assertThat(jdbc.queryForObject(
				"select count(*) from equipment_reservations where equipment_type_id = ? and issued", Integer.class,
				type)).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select sum(l.quantity) from equipment_issue_lines l join equipment_issues i on i.id = l.issue_id
				where l.equipment_type_id = ? and i.status = 'ISSUED'
				""", Integer.class, type)).isEqualTo(10);
	}


	private UUID draft(OffsetDateTime start) {
		UUID meal = UUID.randomUUID();
		meals.add(meal);
		jdbc.update(
				"""
						insert into meals(id, order_id, event_type, address, starts_at, ends_at, equipment_starts_at, equipment_ends_at,
							original_serving_tables, serving_tables, setup_tables, setup_chairs, status)
						values (?, ?, 'Tiệc', 'HCM', ?, ?, ?, ?, 10, 10, 10, 10, 'PREPARING')
						""",
				meal, order, start, start.plusHours(4), start, start.plusDays(1));
		jdbc.update(
				"""
						insert into equipment_reservations(id, meal_id, equipment_type_id, quantity, starts_at, ends_at, status, issued)
						values (?, ?, ?, 10, ?, ?, 'CONFIRMED', false)
						""",
				UUID.randomUUID(), meal, type, start, start.plusDays(1));
		return equipment.draft(meal, new IssueInput(List.of(new IssueLineInput(type, 10)))).id();
	}
}
