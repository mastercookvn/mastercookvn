package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import mastercookvn.mastercookvn.accounts.AccountDtos.*;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
class AccountLifecycleIT {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private PasswordEncoder passwords;

	@Autowired
	private JsonMapper json;

	private final UUID customerId = UUID.randomUUID();

	private final UUID staffId = UUID.randomUUID();

	private final UUID managerId = UUID.randomUUID();

	private final String customerPhone = randomPhone();

	private final String managerPhone = randomPhone();

	private final String peerAddress = "2001:db8:" + UUID.randomUUID().toString().substring(0, 4) + "::1";

	@BeforeEach
	void prepareExistingProfilesAndManager() {
		jdbc.update("insert into customers(id, name, phone, contact_address, notes) values (?, ?, ?, ?, ?)", customerId,
				"Nguyễn An", customerPhone, "Địa chỉ đã lưu", "Lịch sử khách đặt hộ");
		jdbc.update("insert into staff(id, name, phone, type, position, status) values (?, ?, ?, ?, ?, ?)", staffId,
				"Nhân viên độc lập", randomPhone(), "PERMANENT", "SERVER", "ACTIVE");
		jdbc.update("insert into accounts(id, phone, password_hash, display_name, status) values (?, ?, ?, ?, ?)",
				managerId, managerPhone, passwords.encode("manager-password"), "Quản lý kiểm thử", "ACTIVE");
		jdbc.update(
				"insert into account_roles(account_id, role_id) select ?, id from roles where code = 'BRANCH_MANAGER'",
				managerId);
	}


	@AfterEach
	void removeOnlyOwnedFixtures() {
		List<UUID> ids = new ArrayList<>(
				jdbc.queryForList("select id from accounts where customer_id = ?", UUID.class, customerId));
		ids.add(managerId);
		for (UUID id : ids) {
			jdbc.update("delete from account_security_events where actor_id = ? or subject_id = ?", id, id);
		}
		for (UUID id : ids) {
			jdbc.update(
					"delete from refresh_tokens where session_id in (select id from refresh_sessions where account_id = ?)",
					id);
			jdbc.update("delete from refresh_sessions where account_id = ?", id);
			jdbc.update("delete from account_roles where account_id = ?", id);
			jdbc.update("delete from accounts where id = ?", id);
		}
		jdbc.update("delete from customers where id = ?", customerId);
		jdbc.update("delete from staff where id = ?", staffId);
	}


	@Test
	void completesTheCommittedCustomerAndManagerAuthenticationLifecycle() throws Exception {
		LoginTokens manager = signIn(managerPhone, "manager-password");
		LoginTokens registered = tokens(post("/api/v1/auth/registrations"),
				new RegisterCustomer("  NGUYỄN   AN ", "+84" + customerPhone.substring(1), "initial-password"), 201);
		UUID accountId = registered.account().id();
		assertThat(registered.account().customerId()).isEqualTo(customerId);
		assertThat(registered.account().roles()).containsExactly(Role.CUSTOMER);
		current(registered.accessToken(), 200);
		mvc.perform(body(put("/api/v1/auth/password"), new ChangePassword("initial-password", "changed-password"))
				.header("Authorization", "Bearer " + registered.accessToken())).andExpect(status().isNoContent())
				.andExpect(content().string(""));
		rejectedPair(registered);
		LoginTokens changed = signIn(customerPhone, "changed-password");
		mvc.perform(atPeer(get("/api/v1/customers")).header("Authorization", "Bearer " + changed.accessToken()))
				.andExpect(status().isForbidden());

		updateRoles(manager.accessToken(), accountId, Set.of(Role.CONSULTANT));
		rejectedPair(changed);
		LoginTokens consultant = signIn(customerPhone, "changed-password");
		assertThat(consultant.account().roles()).containsExactlyInAnyOrder(Role.CUSTOMER, Role.CONSULTANT);
		assertThat(consultant.account().staffId()).isEqualTo(staffId);
		mvc.perform(atPeer(get("/api/v1/customers")).header("Authorization", "Bearer " + consultant.accessToken()))
				.andExpect(status().isOk());
		updateRoles(manager.accessToken(), accountId, Set.of());
		rejectedPair(consultant);
		LoginTokens customer = signIn(customerPhone, "changed-password");
		assertThat(customer.account().roles()).containsExactly(Role.CUSTOMER);
		mvc.perform(atPeer(get("/api/v1/customers")).header("Authorization", "Bearer " + customer.accessToken()))
				.andExpect(status().isForbidden());

		mvc.perform(body(put("/api/v1/accounts/{id}/lock", accountId), new AccountLock(true)).header("Authorization",
				"Bearer " + manager.accessToken())).andExpect(status().isOk());
		rejectedPair(customer);
		mvc.perform(body(post("/api/v1/auth/session"), new SignIn(customerPhone, "changed-password")))
				.andExpect(status().isUnauthorized());
		mvc.perform(body(put("/api/v1/accounts/{id}/lock", accountId), new AccountLock(false)).header("Authorization",
				"Bearer " + manager.accessToken())).andExpect(status().isOk());
		rejectedPair(customer);
		LoginTokens unlocked = signIn(customerPhone, "changed-password");
		jdbc.update("update accounts set failed_login_attempts = 3 where id = ?", accountId);
		mvc.perform(body(put("/api/v1/accounts/{id}/password", accountId), new ResetPassword("reset-password"))
				.header("Authorization", "Bearer " + manager.accessToken())).andExpect(status().isNoContent());
		assertThat(jdbc.queryForObject("select failed_login_attempts from accounts where id = ?", Integer.class,
				accountId)).isZero();
		rejectedPair(unlocked);
		mvc.perform(body(post("/api/v1/auth/session"), new SignIn(customerPhone, "changed-password")))
				.andExpect(status().isUnauthorized());
		LoginTokens reset = signIn(customerPhone, "reset-password");
		current(reset.accessToken(), 200);
		assertThat(reset.account().customerId()).isEqualTo(customerId);
		assertThat(reset.account().staffId()).isEqualTo(staffId);
		assertThat(jdbc.queryForObject("select failed_login_attempts from accounts where id = ?", Integer.class,
				accountId)).isZero();
		assertThat(jdbc.queryForObject("select contact_address from customers where id = ?", String.class, customerId))
				.isEqualTo("Địa chỉ đã lưu");
		assertThat(jdbc.queryForObject("select notes from customers where id = ?", String.class, customerId))
				.isEqualTo("Lịch sử khách đặt hộ");
		assertThat(jdbc.queryForObject("select count(*) from account_security_events where subject_id = ?",
				Integer.class, accountId)).isEqualTo(7);
		String hash = jdbc.queryForObject("select password_hash from accounts where id = ?", String.class, accountId);
		assertThat(passwords.matches("reset-password", hash)).isTrue();
		assertThat(passwords.matches("changed-password", hash)).isFalse();
	}


	private void updateRoles(String managerAccess, UUID accountId, Set<Role> roles) throws Exception {
		UpdateAccount update = UpdateAccount.builder().displayName("Nguyễn An").phone(customerPhone).roles(roles)
				.staffId(staffId).build();
		mvc.perform(body(put("/api/v1/accounts/{id}", accountId), update).header("Authorization",
				"Bearer " + managerAccess)).andExpect(status().isOk());
	}


	@Test
	void managerUnlockAfterFailedPasswordLockoutDoesNotRestoreOldCredentials() throws Exception {
		LoginTokens manager = signIn(managerPhone, "manager-password");
		LoginTokens registered = tokens(post("/api/v1/auth/registrations"),
				new RegisterCustomer("Nguyễn An", customerPhone, "initial-password"), 201);
		for (int attempt = 0; attempt < 5; attempt++) {
			mvc.perform(body(post("/api/v1/auth/session"), new SignIn(customerPhone, "incorrect")))
					.andExpect(status().isUnauthorized());
		}
		UUID accountId = registered.account().id();
		assertThat(jdbc.queryForObject("select status from accounts where id = ?", String.class, accountId))
				.isEqualTo(Account.LOCKED_STATUS);
		assertThat(
				jdbc.queryForObject("select count(*) from refresh_sessions where account_id = ? and revoked_at is null",
						Integer.class, accountId))
				.isZero();
		current(registered.accessToken(), 401);
		mvc.perform(body(put("/api/v1/accounts/{id}/lock", accountId), new AccountLock(false)).header("Authorization",
				"Bearer " + manager.accessToken())).andExpect(status().isOk());
		rejectedPair(registered);
		current(signIn(customerPhone, "initial-password").accessToken(), 200);
	}


	private void rejectedPair(LoginTokens pair) throws Exception {
		current(pair.accessToken(), 401);
		mvc.perform(body(post("/api/v1/auth/refresh"), new RefreshCredentials(pair.refreshToken())))
				.andExpect(status().isUnauthorized());
	}


	private void current(String access, int expected) throws Exception {
		mvc.perform(atPeer(get("/api/v1/auth/session")).header("Authorization", "Bearer " + access))
				.andExpect(status().is(expected))
				.andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
	}


	private LoginTokens signIn(String phone, String password) throws Exception {
		return tokens(post("/api/v1/auth/session"), new SignIn(phone, password), 200);
	}


	private LoginTokens tokens(MockHttpServletRequestBuilder request, Object input, int expected) throws Exception {
		var response = mvc.perform(body(request, input)).andExpect(status().is(expected))
				.andExpect(header().doesNotExist("Set-Cookie")).andReturn().getResponse();
		return json.readValue(response.getContentAsString(), LoginTokens.class);
	}


	private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object input) throws Exception {
		return atPeer(request).contentType("application/json").content(json.writeValueAsString(input));
	}


	private MockHttpServletRequestBuilder atPeer(MockHttpServletRequestBuilder request) {
		return request.with(value -> {
			value.setRemoteAddr(peerAddress);
			return value;
		});
	}


	private static String randomPhone() {
		return "09%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000));
	}
}
