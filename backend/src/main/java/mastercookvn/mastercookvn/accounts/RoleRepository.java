package mastercookvn.mastercookvn.accounts;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.persistence.DomainTypes.RoleCode;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleRepository extends EntityRepository<Role> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from Role r where r.code = :code")
	Optional<Role> findByCodeForUpdate(@Param("code") RoleCode code);
}
