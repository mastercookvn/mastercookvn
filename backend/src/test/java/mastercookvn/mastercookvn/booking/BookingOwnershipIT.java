package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.AccountDtos.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@ActiveProfiles({"api", "integration-test"})
@Import(BookingTestClock.class)
@Transactional
class BookingOwnershipIT {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private PasswordEncoder passwords;

	@Autowired
	private JsonMapper json;

	@Test
	void ownerScopeAppliesBeforePaginationAndCannotBeWidened() throws Exception {
		var owner = signIn("CUSTOMER");
		var stranger = signIn("CUSTOMER");
		var own = create(owner);
		var other = create(stranger);
		mvc.perform(bearer(get("/api/v1/orders").param("size", "1"), owner)).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].id").value(own.id().toString()));
		mvc.perform(
				bearer(get("/api/v1/orders").param("customerId", stranger.account().customerId().toString()), owner))
				.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].id").value(own.id().toString()));
		mvc.perform(bearer(get("/api/v1/orders/{id}", own.id()), owner)).andExpect(status().isOk());
		mvc.perform(bearer(get("/api/v1/orders/{id}", other.id()), owner)).andExpect(status().isNotFound());
		mvc.perform(bearer(get("/api/v1/meals/{id}", other.meals().getFirst().id()), owner))
				.andExpect(status().isNotFound());
		mvc.perform(bearer(get("/api/v1/meals/{id}", own.meals().getFirst().id()), owner)).andExpect(status().isOk());
		mvc.perform(bearer(get("/api/v1/orders").param("sort", "customer.password,asc"), owner))
				.andExpect(status().isBadRequest());
	}


	@Test
	void missingOrInvalidBearerCannotReadOrderOrMeal() throws Exception {
		var owner = signIn("CUSTOMER");
		var order = create(owner);
		mvc.perform(get("/api/v1/orders/{id}", order.id())).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/meals/{id}", order.meals().getFirst().id()).header("Authorization", "Bearer invalid"))
				.andExpect(status().isUnauthorized());
	}


	@Test
	void consultantCanCreateOnBehalfButStorekeeperCannotReadFinancialDetails() throws Exception {
		var consultant = signIn("CONSULTANT");
		var storekeeper = signIn("STOREKEEPER");
		var phone = "0900789022";
		var input = new OnBehalfOrderInput("Khách tư vấn", phone, null, null, "Nội bộ", List.of(meal()));
		var response = mvc
				.perform(bearer(post("/api/v1/orders/on-behalf"), consultant)
						.header("Idempotency-Key", UUID.randomUUID()).contentType("application/json")
						.content(json.writeValueAsString(input)))
				.andExpect(status().isCreated()).andReturn().getResponse();
		var order = json.readValue(response.getContentAsString(), OrderView.class);
		assertThat(order.createdById()).isEqualTo(consultant.account().id());
		mvc.perform(bearer(get("/api/v1/orders/{id}", order.id()), consultant)).andExpect(status().isOk());
		mvc.perform(bearer(get("/api/v1/orders/{id}", order.id()), storekeeper)).andExpect(status().isForbidden());
		mvc.perform(bearer(get("/api/v1/meals/{id}", order.meals().getFirst().id()), storekeeper))
				.andExpect(status().isOk()).andExpect(jsonPath("$.price").doesNotExist())
				.andExpect(jsonPath("$.contactPhone").doesNotExist()).andExpect(jsonPath("$.notes").doesNotExist());
	}


	@Test
	void internalFiltersUseVietnamDatesAndAggregateEachMealOnce() throws Exception {
		var owner = signIn("CUSTOMER");
		var consultant = signIn("CONSULTANT");
		var first = meal().toBuilder().startsAt(OffsetDateTime.parse("2027-01-12T16:30:00Z"))
				.endsAt(OffsetDateTime.parse("2027-01-12T17:00:00Z")).build();
		var second = meal().toBuilder().startsAt(OffsetDateTime.parse("2027-01-12T17:30:00Z"))
				.endsAt(OffsetDateTime.parse("2027-01-12T20:00:00Z")).build();
		mvc.perform(bearer(post("/api/v1/orders"), owner).header("Idempotency-Key", UUID.randomUUID())
				.contentType("application/json")
				.content(json.writeValueAsString(new CustomerOrderInput(null, List.of(first, second)))))
				.andExpect(status().isCreated());
		mvc.perform(
				bearer(get("/api/v1/orders"), consultant).param("customerId", owner.account().customerId().toString())
						.param("status", "PENDING").param("mealFrom", "2027-01-13").param("mealTo", "2027-01-13")
						.param("q", "Khách").param("sort", "firstMealAt,desc"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].mealCount").value(2))
				.andExpect(jsonPath("$.items[0].total").value(200000));
		mvc.perform(bearer(get("/api/v1/orders"), consultant).param("q", "%")).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
		mvc.perform(bearer(get("/api/v1/meals"), consultant).param("from", "2027-01-13").param("to", "2027-01-13")
				.param("status", "PLANNED")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].id").exists());
	}


	private OrderView create(LoginTokens login) throws Exception {
		var response = mvc
				.perform(bearer(post("/api/v1/orders"), login).header("Idempotency-Key", UUID.randomUUID())
						.contentType("application/json")
						.content(json.writeValueAsString(new CustomerOrderInput(null, List.of(meal())))))
				.andExpect(status().isCreated()).andReturn().getResponse();
		return json.readValue(response.getContentAsString(), OrderView.class);
	}


	private MealInput meal() {
		UUID category = UUID.randomUUID();
		UUID dish = UUID.randomUUID();
		jdbc.update("insert into dish_categories(id,name,active,sort_order) values (?, ?, true, 0)", category,
				"Ownership-" + category);
		jdbc.update(
				"insert into dishes(id,category_id,name,standard_price,available) values (?, ?, 'Món', 100000, true)",
				dish, category);
		var start = OffsetDateTime.parse("2027-01-12T11:00:00+07:00");
		return MealInput.builder().eventType("Tiệc gia đình").address("Hà Nội").startsAt(start)
				.endsAt(start.plusHours(3)).servingTables(1).setupTables(1).setupChairs(10).dishIds(List.of(dish))
				.services(List.of()).contactName("Liên hệ riêng").contactPhone("0900789023").notes("Ghi chú riêng")
				.build();
	}


	private LoginTokens signIn(String role) throws Exception {
		UUID id = UUID.randomUUID();
		String phone = "09"
				+ Long.toString(Math.floorMod(id.getMostSignificantBits(), 100_000_000L) + 100_000_000L).substring(1);
		UUID customer = null;
		if (role.equals("CUSTOMER")) {
			customer = UUID.randomUUID();
			jdbc.update("insert into customers(id,name,phone) values (?, 'Khách', ?)", customer, phone);
		}
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status, customer_id)
				values (?, ?, ?, 'Booking ownership', 'ACTIVE', ?)
				""", id, phone, passwords.encode("test-password"), customer);
		jdbc.update("insert into account_roles(account_id, role_id) select ?, id from roles where code = ?", id, role);
		var response = mvc.perform(post("/api/v1/auth/session").with(request -> {
			request.setRemoteAddr("2001:db8:" + id.toString().substring(0, 4) + "::1");
			return request;
		}).contentType("application/json").content(json.writeValueAsString(new SignIn(phone, "test-password"))))
				.andExpect(status().isOk()).andReturn().getResponse();
		return json.readValue(response.getContentAsString(), LoginTokens.class);
	}


	private static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, LoginTokens login) {
		return request.header("Authorization", "Bearer " + login.accessToken());
	}
}
