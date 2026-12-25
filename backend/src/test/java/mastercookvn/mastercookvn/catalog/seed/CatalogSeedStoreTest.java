package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class CatalogSeedStoreTest {
	private final JdbcTemplate jdbc = mock(JdbcTemplate.class);

	private final CatalogSeedStore store = new CatalogSeedStore(jdbc);

	private final OperationsSeed operations = new CatalogSeedLoader().loadOperations();


	@Test
	void matchingAccountPhoneFailsBeforeOperationsTableChecks() {
		var phone = operations.staff().getFirst().phone();
		when(jdbc.queryForObject("SELECT count(*) FROM accounts WHERE phone = ?", Integer.class, phone)).thenReturn(1);
		assertThatThrownBy(() -> store.assertNoCollisions(operations)).isInstanceOfSatisfying(
				CatalogSeedConflictException.class,
				failure -> org.assertj.core.api.Assertions.assertThat(failure.reason())
						.isEqualTo(CatalogSeedConflictException.Reason.EXISTING_OPERATIONS_CONFLICT));
		verify(jdbc, never()).queryForList(startsWith("SELECT id, name"));
	}


	@Test
	void noncollidingAccountsAllowExistingOperationsChecks() {
		when(jdbc.queryForObject(eq("SELECT count(*) FROM accounts WHERE phone = ?"), eq(Integer.class), anyString()))
				.thenReturn(0);
		store.assertNoCollisions(operations);
		for (var person : operations.staff()) {
			verify(jdbc).queryForObject("SELECT count(*) FROM accounts WHERE phone = ?", Integer.class, person.phone());
		}
		verify(jdbc).queryForList("SELECT id, name FROM equipment_types");
		verify(jdbc).queryForList("SELECT id, name, phone FROM staff");
		verify(jdbc).queryForList("SELECT id, name FROM services");
	}


	@Test
	void accountTableIsLockedBeforePreflightRowsAreRead() {
		when(jdbc.queryForList(eq("SELECT phone, status FROM accounts WHERE id = ? FOR UPDATE"),
				any(java.util.UUID.class))).thenReturn(List.of(Map.of("phone", "wrong", "status", "ACTIVE")));
		assertThatThrownBy(store::assertAccounts).isInstanceOf(CatalogSeedConflictException.class);
		var order = inOrder(jdbc);
		order.verify(jdbc).execute("LOCK TABLE accounts IN EXCLUSIVE MODE");
		order.verify(jdbc).queryForList(eq("SELECT phone, status FROM accounts WHERE id = ? FOR UPDATE"),
				any(java.util.UUID.class));
	}
}
