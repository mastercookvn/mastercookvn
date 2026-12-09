package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import mastercookvn.mastercookvn.persistence.EntityRepository;

public interface CustomerRepository extends EntityRepository<Customer> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Customer c where c.phone = :phone")
	Optional<Customer> findForRegistration(String phone);


	@Modifying
	@Query(value = "insert into customers (id, version, name, phone) values (:id, 0, :name, :phone) on conflict (phone) do nothing", nativeQuery = true)
	int insertIfAbsent(UUID id, String name, String phone);
}
