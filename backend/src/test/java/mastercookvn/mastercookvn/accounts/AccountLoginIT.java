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
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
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
	void databaseCredentialsCreateSessionWithDatabaseRoles() throws Exception {
		var result = mvc.perform(post("/api/v1/auth/session").with(csrf()).contentType("application/json").content("""
				{"phone":"%s","password":"correct"}
				""".formatted(phone))).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(accountId.toString()))
				.andExpect(jsonPath("$.roles[0]").value("CONSULTANT")).andReturn();
		var session = (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);
		assertThat(session).isNotNull();
		mvc.perform(get("/api/v1/orders").session(session)).andExpect(status().isNotImplemented());
		mvc.perform(get("/api/v1/business-settings").session(session)).andExpect(status().isForbidden());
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
