package mastercookvn.mastercookvn.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import mastercookvn.mastercookvn.accounts.AccountDtos.LoginTokens;
import mastercookvn.mastercookvn.accounts.AccountDtos.SignIn;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@ActiveProfiles({"integration-test", "api"})
class BusinessApiAuthorizationIT {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private PasswordEncoder passwords;

	@Autowired
	private JsonMapper json;

	private final List<UUID> accounts = new ArrayList<>();

	private final String categoryName = "IT-AUTH-" + UUID.randomUUID();

	@AfterEach
	void removeOnlyOwnedFixtures() {
		jdbc.update("delete from dish_categories where name = ?", categoryName);
		for (UUID account : accounts) {
			jdbc.update("delete from account_security_events where actor_id = ? or subject_id = ?", account, account);
		}
		for (UUID account : accounts) {
			jdbc.update(
					"delete from refresh_tokens where session_id in (select id from refresh_sessions where account_id = ?)",
					account);
			jdbc.update("delete from refresh_sessions where account_id = ?", account);
			jdbc.update("delete from account_roles where account_id = ?", account);
			jdbc.update("delete from accounts where id = ?", account);
		}
	}


	@Test
	void businessRolesAreEnforcedOutsideReview() throws Exception {
		LoginTokens manager = signIn(Role.BRANCH_MANAGER);
		LoginTokens storekeeper = signIn(Role.STOREKEEPER);
		LoginTokens accountant = signIn(Role.ACCOUNTANT);
		LoginTokens consultant = signIn(Role.CONSULTANT);

		mvc.perform(get("/api/v1/dishes")).andExpect(status().isOk());
		mvc.perform(get("/api/v1/dishes").param("sort", "notAField,asc")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/ingredient-purchases")).andExpect(status().isUnauthorized());
		mvc.perform(bearer(get("/api/v1/ingredient-purchases"), consultant)).andExpect(status().isForbidden());
		mvc.perform(bearer(get("/api/v1/ingredient-purchases"), storekeeper)).andExpect(status().isOk());
		mvc.perform(bearer(get("/api/v1/ingredient-purchases"), accountant)).andExpect(status().isOk());
		mvc.perform(bearer(get("/api/v1/equipment-issues"), accountant)).andExpect(status().isForbidden());
		mvc.perform(bearer(get("/api/v1/equipment-issues"), storekeeper)).andExpect(status().isOk());
		mvc.perform(bearer(get("/api/v1/equipment-issues"), manager)).andExpect(status().isOk());
		String input = json.writeValueAsString(java.util.Map.of("name", categoryName, "sortOrder", 0, "active", true));
		mvc.perform(bearer(post("/api/v1/dish-categories"), consultant).contentType("application/json").content(input))
				.andExpect(status().isForbidden());
		assertThat(
				jdbc.queryForObject("select count(*) from dish_categories where name = ?", Integer.class, categoryName))
				.isZero();
		mvc.perform(bearer(post("/api/v1/dish-categories"), manager).contentType("application/json").content(input))
				.andExpect(status().isCreated());
		assertThat(
				jdbc.queryForObject("select count(*) from dish_categories where name = ?", Integer.class, categoryName))
				.isEqualTo(1);
	}


	@Test
	void operationPolicyDoesNotExposeManagerSettings() throws Exception {
		String policy = "/api/v1/operational-policy";
		var hr = signIn(Role.HR_MANAGER);
		var storekeeper = signIn(Role.STOREKEEPER);
		mvc.perform(bearer(get(policy), hr)).andExpect(status().isOk())
				.andExpect(jsonPath("$.staffArrivalBeforeHours").isNumber())
				.andExpect(jsonPath("$.targetFoodCost").doesNotExist());
		mvc.perform(bearer(get(policy), storekeeper)).andExpect(status().isOk())
				.andExpect(jsonPath("$.compensationExemptLossRate").isNumber())
				.andExpect(jsonPath("$.maximumFailedLoginAttempts").doesNotExist());
		mvc.perform(bearer(get("/api/v1/business-settings"), hr)).andExpect(status().isForbidden());
		mvc.perform(bearer(get(policy), signIn(Role.CONSULTANT))).andExpect(status().isForbidden());
	}


	@Test
	void twoManagerRemovalsPreserveOneActiveManager() throws Exception {
		LoginTokens first = signIn(Role.BRANCH_MANAGER);
		LoginTokens second = signIn(Role.BRANCH_MANAGER);
		assertThat(jdbc.queryForObject("""
				select count(*) from accounts a join account_roles ar on ar.account_id = a.id
				join roles r on r.id = ar.role_id where a.status = 'ACTIVE' and r.code = 'BRANCH_MANAGER'
				""", Integer.class)).as("the dedicated database contains only the two fixture managers").isEqualTo(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try (var executor = Executors.newFixedThreadPool(2)) {
			var outcomes = List.of(first, second).stream().map(manager -> executor.submit(() -> {
				ready.countDown();
				assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
				return mvc
						.perform(bearer(put("/api/v1/accounts/{id}", manager.account().id()), manager)
								.contentType("application/json")
								.content(json.writeValueAsString(java.util.Map.of("displayName", "IT manager", "phone",
										manager.account().phone(), "roles", List.of("CONSULTANT")))))
						.andReturn().getResponse();
			})).toList();
			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();
			var responses = List.of(outcomes.getFirst().get(20, TimeUnit.SECONDS),
					outcomes.getLast().get(20, TimeUnit.SECONDS));
			assertThat(responses).extracting(response -> response.getStatus()).containsExactlyInAnyOrder(200, 409);
			var rejected = responses.stream().filter(response -> response.getStatus() == 409).findFirst().orElseThrow();
			assertThat(json.readTree(rejected.getContentAsString()).path("code").asString())
					.isEqualTo("LAST_BRANCH_MANAGER");
		} finally {
			start.countDown();
		}
		assertThat(jdbc.queryForObject("""
				select count(*) from account_roles ar join roles r on r.id = ar.role_id
				where ar.account_id in (?, ?) and r.code = 'BRANCH_MANAGER'
				""", Integer.class, first.account().id(), second.account().id())).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select count(*) from account_security_events where subject_id in (?, ?) and action = 'UPDATE_ACCOUNT'
				""", Integer.class, first.account().id(), second.account().id())).isEqualTo(1);
	}


	private LoginTokens signIn(Role role) throws Exception {
		UUID id = UUID.randomUUID();
		String phone = "09"
				+ Long.toString(Math.abs(id.getMostSignificantBits()) % 100_000_000L + 100_000_000L).substring(1);
		jdbc.update(
				"insert into accounts(id, phone, password_hash, display_name, status) values (?, ?, ?, 'IT business roles', 'ACTIVE')",
				id, phone, passwords.encode("test-password"));
		accounts.add(id);
		jdbc.update("insert into account_roles(account_id, role_id) select ?, id from roles where code = ?", id,
				role.name());
		var response = mvc.perform(post("/api/v1/auth/session").with(request -> {
			request.setRemoteAddr("2001:db8:" + id.toString().substring(0, 4) + "::1");
			return request;
		}).contentType("application/json").content(json.writeValueAsString(new SignIn(phone, "test-password"))))
				.andExpect(status().isOk()).andReturn().getResponse();
		return json.readValue(response.getContentAsString(), LoginTokens.class);
	}


	private MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, LoginTokens login) {
		return request.header("Authorization", "Bearer " + login.accessToken());
	}
}
