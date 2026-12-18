package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.time.OffsetDateTime;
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
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("integration-test")
@Import({BookingConcurrencyIT.ActorConfiguration.class, BookingTestClock.class})
class BookingConcurrencyIT {
	private static final UUID ACTOR = UUID.fromString("d4798e36-8ad9-4b58-9553-544b5b26070f");

	@Autowired
	private BookingService bookings;

	@Autowired
	private JdbcTemplate jdbc;

	private final UUID category = UUID.randomUUID();

	private final UUID dish = UUID.randomUUID();

	private String phone;

	@BeforeEach
	void createCommittedFixtures() {
		phone = "09"
				+ Long.toString(Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 100_000_000L) + 100_000_000L)
						.substring(1);
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status)
				values (?, '0900789033', 'not-a-login-hash', 'Booking concurrency', 'ACTIVE')
				""", ACTOR);
		jdbc.update("insert into dish_categories(id,name,active,sort_order) values (?, ?, true, 0)", category,
				"Concurrency-" + category);
		jdbc.update(
				"insert into dishes(id,category_id,name,standard_price,available) values (?, ?, 'Món', 100000, true)",
				dish, category);
	}


	@AfterEach
	void removeOnlyOwnedFixtures() {
		jdbc.update("delete from booking_requests where actor_id = ?", ACTOR);
		jdbc.update(
				"delete from order_short_menu_warnings where order_id in (select id from orders where created_by_id = ?)",
				ACTOR);
		for (String table : List.of("meal_prices", "meal_dishes", "meal_services")) {
			jdbc.update("delete from " + table
					+ " where meal_id in (select m.id from meals m join orders o on o.id = m.order_id where o.created_by_id = ?)",
					ACTOR);
		}
		jdbc.update("delete from meals where order_id in (select id from orders where created_by_id = ?)", ACTOR);
		jdbc.update("delete from orders where created_by_id = ?", ACTOR);
		jdbc.update("delete from customers where phone = ?", phone);
		jdbc.update("delete from dishes where id = ?", dish);
		jdbc.update("delete from dish_categories where id = ?", category);
		jdbc.update("delete from accounts where id = ?", ACTOR);
	}


	@Test
	void concurrentCustomerLinkCreatesOneProfile() throws Exception {
		var results = concurrent(List.of(UUID.randomUUID(), UUID.randomUUID()));
		assertThat(results).extracting(order -> order.customer().id()).containsOnly(results.getFirst().customer().id());
		assertThat(results).extracting(OrderView::id).doesNotHaveDuplicates();
		assertThat(jdbc.queryForObject("select count(*) from customers where phone = ?", Long.class, phone))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("select count(*) from orders where created_by_id = ?", Long.class, ACTOR))
				.isEqualTo(2);
		assertThat(jdbc.queryForObject("select count(*) from accounts where phone = ?", Long.class, phone)).isZero();
	}


	@Test
	void simultaneousSameKeyReturnsOneCommittedOrder() throws Exception {
		UUID key = UUID.randomUUID();
		var results = concurrent(List.of(key, key));
		assertThat(results).extracting(OrderView::id).containsOnly(results.getFirst().id());
		assertThat(jdbc.queryForObject("select count(*) from orders where created_by_id = ?", Long.class, ACTOR))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("select count(*) from booking_requests where actor_id = ? and order_id = ?",
				Long.class, ACTOR, results.getFirst().id())).isEqualTo(1);
	}


	private List<OrderView> concurrent(List<UUID> keys) throws Exception {
		var startAt = OffsetDateTime.parse("2027-01-12T11:00:00+07:00");
		var meal = MealInput.builder().eventType("Tiệc").address("Hà Nội").startsAt(startAt)
				.endsAt(startAt.plusHours(3)).servingTables(1).setupTables(1).setupChairs(10).dishIds(List.of(dish))
				.services(List.of()).build();
		var input = new OnBehalfOrderInput("Khách đồng thời", phone, null, null, null, List.of(meal));
		var ready = new CountDownLatch(2);
		var start = new CountDownLatch(1);
		try (var executor = Executors.newFixedThreadPool(2)) {
			var tasks = keys.stream().map(key -> executor.submit(() -> {
				SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ACTOR,
						"unused", AuthorityUtils.createAuthorityList("ROLE_CONSULTANT")));
				try {
					ready.countDown();
					assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
					return bookings.createOnBehalf(key, input);
				} finally {
					SecurityContextHolder.clearContext();
				}
			})).toList();
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			return List.of(tasks.getFirst().get(30, TimeUnit.SECONDS), tasks.getLast().get(30, TimeUnit.SECONDS));
		} finally {
			start.countDown();
		}
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ActorConfiguration {
		@Bean
		@Primary
		CurrentAccount concurrentBookingAccount() {
			return new CurrentAccount() {
				public Optional<UUID> accountId() {
					return Optional.of(ACTOR);
				}


				public UUID requireAccountId() {
					return ACTOR;
				}
			};
		}
	}
}
