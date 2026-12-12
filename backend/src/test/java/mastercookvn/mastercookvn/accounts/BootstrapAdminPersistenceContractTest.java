package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

class BootstrapAdminPersistenceContractTest {
	@Test
	void operatorMutationsDeclareTransactionsAndAuditUsesAnExistingTransaction() throws Exception {
		for (var method : BootstrapAdminService.class.getDeclaredMethods()) {
			if (method.getName().equals("provision") || method.getName().equals("recover")) {
				var transaction = method.getAnnotation(Transactional.class);
				assertThat(transaction).isNotNull();
				assertThat(transaction.readOnly()).isFalse();
				assertThat(transaction.noRollbackFor()).isEmpty();
			}
		}
		var audit = AccountSecurityAudit.class
				.getMethod("record", UUID.class, UUID.class, AccountSecurityAudit.Action.class)
				.getAnnotation(Transactional.class);
		assertThat(audit.propagation()).isEqualTo(Propagation.MANDATORY);
	}


	@Test
	void migrationKeepsManagerHistoryAfterRoleRemovalWithoutSeedingCredentials() throws Exception {
		try (var input = getClass().getResourceAsStream("/db/migration/V8__remember_manager_assignment.sql")) {
			assertThat(input).isNotNull();
			String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
			assertThat(sql).contains("manager_ever_assigned", "DEFAULT false", "SET manager_ever_assigned = true",
					"AFTER INSERT OR UPDATE ON account_roles", "NEW.role_id", "'BRANCH_MANAGER'");
			assertThat(sql).doesNotContain("SET manager_ever_assigned = false", "INSERT INTO accounts", "password_hash",
					"AFTER DELETE");
		}
	}
}
