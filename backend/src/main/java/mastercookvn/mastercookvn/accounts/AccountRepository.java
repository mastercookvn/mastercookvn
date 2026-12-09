package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends EntityRepository<Account> {
	boolean existsByPhone(String phone);


	Account saveAndFlush(Account account);


	@Modifying
	@Query(value = "insert into account_roles (account_id, role_id) select :accountId, id from roles where code = :roleCode", nativeQuery = true)
	int assignRole(UUID accountId, String roleCode);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Account a where a.phone = :phone")
	Optional<Account> findForLogin(String phone);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Account a where a.id = :id")
	Optional<Account> findForUpdate(UUID id);


	@Query("select assignment.role.code from AccountRole assignment where assignment.account.id = :accountId")
	Set<RoleCode> findRoleCodes(UUID accountId);
}
