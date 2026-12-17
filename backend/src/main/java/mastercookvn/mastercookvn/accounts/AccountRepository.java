package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.persistence.EntityRepository;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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


	@Query("select distinct assignment.account.id from AccountRole assignment where assignment.role.code = :roleCode")
	List<UUID> findAccountIdsWithRole(RoleCode roleCode);


	@Query("select a.id from Account a where a.staff.id = :staffId")
	Optional<UUID> findAccountIdByStaffId(UUID staffId);


	@Query("select assignment.role.code from AccountRole assignment where assignment.account.id = :accountId")
	Set<RoleCode> findRoleCodes(UUID accountId);


	@Query("""
			select new mastercookvn.mastercookvn.accounts.AccountRoleCode(assignment.account.id, assignment.role.code)
			from AccountRole assignment
			where assignment.account.id in :accountIds
			""")
	List<AccountRoleCode> findRoleCodesByAccountIds(@Param("accountIds") Collection<UUID> accountIds);


	@Query("""
			select a from Account a
			where (:namePattern is null
					or lower(a.displayName) like :namePattern escape '\\'
					or a.phone like :namePattern escape '\\')
				and (:locked is null
					or (:locked = true and a.status <> :#{T(mastercookvn.mastercookvn.accounts.Account).ACTIVE_STATUS})
					or (:locked = false and a.status = :#{T(mastercookvn.mastercookvn.accounts.Account).ACTIVE_STATUS}))
				and (:roleCode is null or exists (
					select 1 from AccountRole assignment
					where assignment.account = a and assignment.role.code = :roleCode))
			""")
	Page<Account> search(@Param("namePattern") String namePattern, @Param("roleCode") RoleCode roleCode,
			@Param("locked") Boolean locked, Pageable pageable);


	@Query("""
			select count(distinct assignment.account.id) from AccountRole assignment
			where assignment.role.code = :roleCode
				and assignment.account.status = :activeStatus
				and assignment.account.id <> :excludedAccountId
			""")
	long countActiveWithRoleExcept(@Param("roleCode") RoleCode roleCode, @Param("activeStatus") String activeStatus,
			@Param("excludedAccountId") UUID excludedAccountId);


	@Query("""
			select count(distinct assignment.account.id) from AccountRole assignment
			where assignment.role.code = :roleCode and assignment.account.status = :activeStatus
			""")
	long countActiveWithRole(@Param("roleCode") RoleCode roleCode, @Param("activeStatus") String activeStatus);


	@Modifying(flushAutomatically = true)
	@Query(value = "delete from account_roles where account_id = :accountId and role_id not in (select id from roles where code = :customerCode)", nativeQuery = true)
	int deleteInternalRoles(@Param("accountId") UUID accountId, @Param("customerCode") String customerCode);
}
