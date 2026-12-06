package mastercookvn.mastercookvn.accounts;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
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
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@ActiveProfiles({"integration-test", "api"})
class AccountLoginIT {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private AccountLoginService login;

	@Autowired
	private PasswordEncoder passwords;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private JsonMapper mapper;

	private UUID accountId;

	private UUID roleId;

	private boolean createdRole;

	private String phone;

	@BeforeEach
	void setUp() {
		accountId = UUID.randomUUID();
		phone = "09%08d".formatted(java.util.concurrent.ThreadLocalRandom.current().nextInt(100_000_000));
		jdbc.update("insert into accounts(id, phone, password_hash, display_name, status) values (?, ?, ?, ?, ?)",
				accountId, phone, passwords.encode("correct"), "Đăng nhập thử", Account.ACTIVE_STATUS);
		createdRole = jdbc.update(
				"insert into roles(id, code, name) values (?, 'CONSULTANT', 'Tư vấn') on conflict (code) do nothing",
				UUID.randomUUID()) == 1;
		roleId = jdbc.queryForObject("select id from roles where code = 'CONSULTANT'", UUID.class);
		jdbc.update("insert into account_roles(account_id, role_id) values (?, ?)", accountId, roleId);
	}


	@AfterEach
	void cleanUp() {
		if (accountId != null) {
			jdbc.update(
					"delete from refresh_tokens where session_id in (select id from refresh_sessions where account_id = ?)",
					accountId);
			jdbc.update("delete from refresh_sessions where account_id = ?", accountId);
			jdbc.update("delete from account_roles where account_id = ?", accountId);
			jdbc.update("delete from accounts where id = ?", accountId);
		}
		if (createdRole) {
			jdbc.update("delete from roles where id = ?", roleId);
		}
	}


	@Test
	void failedAttemptsCommitDespiteAuthenticationExceptionAndSuccessResetsThem() {
		assertThatThrownBy(() -> login.authenticate(new AccountDtos.SignIn(phone, "wrong")))
				.isInstanceOf(InvalidCredentialsException.class);
		assertThat(jdbc.queryForObject("select failed_login_attempts from accounts where id = ?", Integer.class,
				accountId)).isEqualTo(1);
		assertThat(login.authenticate(new AccountDtos.SignIn("+84" + phone.substring(1), "correct")).roles())
				.containsExactly(mastercookvn.mastercookvn.api.ApiTypes.Role.CONSULTANT);
		assertThat(jdbc.queryForObject("select failed_login_attempts from accounts where id = ?", Integer.class,
				accountId)).isZero();
	}


	@Test
	void databaseCredentialsIssueTokensWithDatabaseRolesAndLogoutRevokesThem() throws Exception {
		var result = mvc.perform(post("/api/v1/auth/session").contentType("application/json").content("""
				{"phone":"%s","password":"correct"}
				""".formatted(phone))).andExpect(status().isOk())
				.andExpect(jsonPath("$.account.id").value(accountId.toString()))
				.andExpect(jsonPath("$.account.roles[0]").value("CONSULTANT")).andReturn();
		assertThat(result.getRequest().getSession(false)).isNull();
		var json = mapper.readTree(result.getResponse().getContentAsString());
		String access = json.get("accessToken").asString();
		String refresh = json.get("refreshToken").asString();
		mvc.perform(get("/api/v1/orders").header("Authorization", "Bearer " + access))
				.andExpect(status().isNotImplemented());
		mvc.perform(get("/api/v1/business-settings").header("Authorization", "Bearer " + access))
				.andExpect(status().isForbidden());
		mvc.perform(delete("/api/v1/auth/session").contentType("application/json")
				.content(mapper.writeValueAsString(new AccountDtos.RefreshCredentials(refresh))))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/orders").header("Authorization", "Bearer " + access))
				.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/auth/refresh").contentType("application/json")
				.content(mapper.writeValueAsString(new AccountDtos.RefreshCredentials(refresh))))
				.andExpect(status().isUnauthorized());
	}


	@Test
	void refreshReplayCommitsRevocationAndInvalidatesReplacementAccess() {
		var first = tokens.issue(accountId);
		var next = tokens.refresh(new AccountDtos.RefreshCredentials(first.refreshToken()));
		assertThat(next.refreshToken()).isNotEqualTo(first.refreshToken());
		assertThatThrownBy(() -> tokens.refresh(new AccountDtos.RefreshCredentials(first.refreshToken())))
				.isInstanceOf(InvalidRefreshTokenException.class);
		assertThatThrownBy(() -> tokens.refresh(new AccountDtos.RefreshCredentials(next.refreshToken())))
				.isInstanceOf(InvalidRefreshTokenException.class);
		assertThat(jdbc.queryForObject(
				"select count(*) from refresh_sessions where account_id = ? and revoked_at is not null", Integer.class,
				accountId)).isEqualTo(1);
	}


	@Autowired
	private TokenLifecycleService tokens;


	@Test
	void competingRefreshesCannotBothSucceedAndReplayRevokesTheFamily() throws Exception {
		var issued = tokens.issue(accountId);
		List<Callable<Boolean>> attempts = List.of(() -> attemptRefresh(issued.refreshToken()),
				() -> attemptRefresh(issued.refreshToken()));
		try (var executor = Executors.newFixedThreadPool(2)) {
			var results = executor.invokeAll(attempts);
			assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
		}
		assertThat(jdbc.queryForObject(
				"select count(*) from refresh_sessions where account_id = ? and revoked_at is not null", Integer.class,
				accountId)).isEqualTo(1);
	}


	private boolean attemptRefresh(String refresh) {
		try {
			tokens.refresh(new AccountDtos.RefreshCredentials(refresh));
			return true;
		} catch (InvalidRefreshTokenException exception) {
			return false;
		}
	}


	@Test
	void concurrentFailuresCannotLoseIncrementsAndLockedAccountRejectsCorrectPassword() throws Exception {
		List<Callable<Void>> attempts = new ArrayList<>();
		for (int index = 0; index < 5; index++) {
			attempts.add(() -> {
				assertThatThrownBy(() -> login.authenticate(new AccountDtos.SignIn(phone, "wrong")))
						.isInstanceOf(InvalidCredentialsException.class);
				return null;
			});
		}
		try (var executor = Executors.newFixedThreadPool(5)) {
			for (var result : executor.invokeAll(attempts)) {
				result.get();
			}
		}
		assertThat(jdbc.queryForObject("select failed_login_attempts from accounts where id = ?", Integer.class,
				accountId)).isEqualTo(5);
		assertThat(jdbc.queryForObject("select status from accounts where id = ?", String.class, accountId))
				.isEqualTo(Account.LOCKED_STATUS);
		assertThatThrownBy(() -> login.authenticate(new AccountDtos.SignIn(phone, "correct")))
				.isInstanceOf(InvalidCredentialsException.class);
	}
}
