package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishCategory;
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
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Import({BookingServiceIT.ActorConfiguration.class, BookingTestClock.class})
@Transactional
class BookingServiceIT {
	@Autowired
	private BookingService bookings;

	@Autowired
	private EntityManager entities;

	@Autowired
	private JdbcTemplate jdbc;

	private static final UUID ACTOR = UUID.fromString("163b0e60-137f-4b26-b32c-90463bf997e5");

	private Customer customer;

	private Dish dish;

	@BeforeEach
	void fixtures() {
		customer = new Customer();
		customer.setName("Khách ban đầu");
		customer.setPhone("0900789011");
		entities.persist(customer);
		entities.flush();
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status, customer_id)
				values (?, '0900789011', 'not-a-login-hash', 'Khách', 'ACTIVE', ?)
				""", ACTOR, customer.getId());
		var category = new DishCategory();
		category.setName("Booking-" + UUID.randomUUID());
		category.setActive(true);
		entities.persist(category);
		dish = new Dish();
		dish.setCategory(category);
		dish.setName("Món đặt tiệc");
		dish.setAvailable(true);
		dish.setStandardPrice(new BigDecimal("1000250"));
		entities.persist(dish);
		entities.flush();
		role("CUSTOMER");
	}


	@AfterEach
	void clearAuthentication() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void allMealsCreatedAtomically() {
		var before = counts();
		var order = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput("Ghi chú", List.of(meal(), meal())));
		assertThat(order.createdById()).isEqualTo(ACTOR);
		assertThat(order.customer().id()).isEqualTo(customer.getId());
		assertThat(order.status().name()).isEqualTo("PENDING");
		assertThat(order.notes()).isEqualTo("Ghi chú");
		assertThat(order.meals()).hasSize(2).allSatisfy(m -> assertThat(m.status().name()).isEqualTo("PLANNED"));
		assertThat(order.total()).isEqualByComparingTo("2001000");
		assertThat(counts()).containsExactly(before.get(0) + 1, before.get(1) + 2, before.get(2), before.get(3));
	}


	@Test
	void invalidSecondMealLeavesNoOrder() {
		var before = counts();
		var invalid = meal().toBuilder().dishIds(List.of(UUID.randomUUID())).build();
		assertThatThrownBy(
				() -> bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(meal(), invalid))))
				.isInstanceOf(InvalidBookingException.class);
		assertThat(counts()).isEqualTo(before);
	}


	@Test
	void sameKeyReplaysSameOrder() {
		var key = UUID.randomUUID();
		var input = new CustomerOrderInput(null, List.of(meal()));
		var first = bookings.createOrder(key, input);
		dish.setAvailable(false);
		entities.flush();
		var replay = bookings.createOrder(key, input);
		assertThat(replay.id()).isEqualTo(first.id());
		assertThat(replay.total()).isEqualByComparingTo(first.total());
		assertThat(jdbc.queryForObject("select count(*) from orders where created_by_id = ?", Long.class, ACTOR))
				.isEqualTo(1);
	}


	@Test
	void differentPayloadWithSameKeyConflicts() {
		var key = UUID.randomUUID();
		var first = bookings.createOrder(key, new CustomerOrderInput(null, List.of(meal())));
		assertThatThrownBy(() -> bookings.createOrder(key, new CustomerOrderInput("Khác", List.of(meal()))))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class)
				.hasMessageContaining("nội dung khác");
		assertThat(jdbc.queryForObject("select count(*) from orders where id = ?", Long.class, first.id()))
				.isEqualTo(1);
	}


	@Test
	void onBehalfMatchesCanonicalPhoneWithoutOverwritingCustomer() {
		role("CONSULTANT");
		var beforeAccounts = jdbc.queryForObject("select count(*) from accounts", Long.class);
		var result = bookings.createOnBehalf(UUID.randomUUID(), new OnBehalfOrderInput("  Khách   ban đầu ",
				"+84 900 789 011", null, "Không ghi đè", null, List.of(meal())));
		assertThat(result.customer().id()).isEqualTo(customer.getId());
		assertThat(result.customer().name()).isEqualTo("Khách ban đầu");
		assertThat(result.customer().contactAddress()).isNull();
		assertThat(jdbc.queryForObject("select count(*) from accounts", Long.class)).isEqualTo(beforeAccounts);
	}


	@Test
	void differentExistingNameNeedsConfirmedCustomerId() {
		role("CONSULTANT");
		var input = new OnBehalfOrderInput("Tên khác", customer.getPhone(), null, null, null, List.of(meal()));
		assertThatThrownBy(() -> bookings.createOnBehalf(UUID.randomUUID(), input))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
		var confirmed = new OnBehalfOrderInput("Tên khác", customer.getPhone(), customer.getId(), null, null,
				List.of(meal()));
		assertThat(bookings.createOnBehalf(UUID.randomUUID(), confirmed).customer().name()).isEqualTo("Khách ban đầu");
	}


	@Test
	void fractionalComponentsSurviveReloadWithoutIntermediateRounding() {
		var service = new mastercookvn.mastercookvn.catalog.Service();
		service.setName("Dịch vụ lẻ");
		service.setUnit("Lượt");
		service.setUnitPrice(new BigDecimal("333"));
		service.setActive(true);
		entities.persist(service);
		var input = meal().toBuilder().services(List.of(new ServiceSelection(service.getId(), new BigDecimal("0.1"))))
				.build();
		var order = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(input)));
		entities.flush();
		entities.clear();
		var reloaded = bookings.order(order.id()).meals().getFirst().price();
		assertThat(reloaded.serviceAmount()).isEqualByComparingTo("33.3");
		assertThat(reloaded.total()).isEqualByComparingTo("1000500");
		assertThat(reloaded.roundingDifference()).isEqualByComparingTo("216.7");
	}


	private MealInput meal() {
		var start = OffsetDateTime.parse("2027-01-12T11:00:00+07:00");
		return MealInput.builder().eventType("Tiệc tự chọn").address("Hà Nội").startsAt(start)
				.endsAt(start.plusHours(3)).servingTables(1).setupTables(1).setupChairs(10)
				.dishIds(List.of(dish.getId())).services(List.of()).build();
	}


	private List<Long> counts() {
		return List.of("orders", "meals", "contracts", "equipment_reservations").stream()
				.map(table -> jdbc.queryForObject("select count(*) from " + table, Long.class)).toList();
	}


	private static void role(String role) {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ACTOR, "unused",
				AuthorityUtils.createAuthorityList("ROLE_" + role)));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ActorConfiguration {
		@Bean
		@Primary
		CurrentAccount bookingTestAccount() {
			return new CurrentAccount() {
				public java.util.Optional<UUID> accountId() {
					return java.util.Optional.of(ACTOR);
				}


				public UUID requireAccountId() {
					return ACTOR;
				}
			};
		}
	}
}
