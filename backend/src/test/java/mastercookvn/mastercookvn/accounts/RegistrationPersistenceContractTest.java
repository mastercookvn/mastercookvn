package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.LockModeType;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import static org.assertj.core.api.Assertions.*;

class RegistrationPersistenceContractTest {
	@Test
	void customerInsertIsConflictSafeAndSubsequentProfileReadUsesWriteLock() throws Exception {
		var insert = CustomerRepository.class.getMethod("insertIfAbsent", UUID.class, String.class, String.class);
		assertThat(insert.isAnnotationPresent(Modifying.class)).isTrue();
		assertThat(insert.getAnnotation(Query.class).nativeQuery()).isTrue();
		assertThat(insert.getAnnotation(Query.class).value()).contains("on conflict (phone) do nothing");
		var lookup = CustomerRepository.class.getMethod("findForRegistration", String.class);
		assertThat(lookup.getAnnotation(Lock.class).value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
		assertThat(lookup.getAnnotation(Query.class).value()).contains("c.phone = :phone");
	}


	@Test
	void forwardMigrationSeedsFixedRoleCodesWithoutOverwritingOrCreatingCredentials() throws Exception {
		try (var resource = getClass().getResourceAsStream("/db/migration/V5__account_roles_and_security_events.sql")) {
			assertThat(resource).isNotNull();
			String migration = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
			for (RoleCode code : RoleCode.values()) {
				assertThat(migration).contains("'" + code.name() + "'");
			}
			assertThat(migration).contains("ON CONFLICT (code) DO NOTHING", "CREATE TABLE account_security_events");
			assertThat(migration).doesNotContain("password", "token_hash", "phone", "INSERT INTO accounts");
		}
	}
}
