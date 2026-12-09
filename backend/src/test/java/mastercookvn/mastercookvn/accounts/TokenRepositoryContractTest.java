package mastercookvn.mastercookvn.accounts;

import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import static org.assertj.core.api.Assertions.*;

class TokenRepositoryContractTest {
	@Test
	void accountAndFamilyMutationQueriesDeclareWriteLocks() throws Exception {
		assertThat(AccountRepository.class.getMethod("findForUpdate", UUID.class).getAnnotation(Lock.class).value())
				.isEqualTo(LockModeType.PESSIMISTIC_WRITE);
		assertThat(RefreshSessionRepository.class.getMethod("findForRotation", UUID.class).getAnnotation(Lock.class)
				.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
		assertThat(AccountRepository.class.getMethod("findForUpdate", UUID.class).getAnnotation(Query.class).value())
				.isEqualTo("select a from Account a where a.id = :id");
	}


	@Test
	void familyRevocationQueryIsScopedAndOrderedBeforeLocking() throws Exception {
		var method = RefreshSessionRepository.class.getMethod("findAllForRevocation", UUID.class);
		assertThat(method.getAnnotation(Lock.class).value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
		assertThat(method.getAnnotation(Query.class).value())
				.isEqualTo("select s from RefreshSession s where s.account.id = :accountId order by s.id");
	}


	@Test
	void initialCredentialLookupProjectsOnlyTheAccountIdWithoutLockingEntities() throws Exception {
		var method = RefreshTokenRepository.class.getMethod("findAccountId", String.class);
		assertThat(method.getAnnotation(Lock.class)).isNull();
		assertThat(method.getAnnotation(Query.class).value())
				.isEqualTo("select t.session.account.id from RefreshToken t where t.tokenHash = :hash");
	}
}
