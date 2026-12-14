package mastercookvn.mastercookvn.contracts;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractRepository extends EntityRepository<Contract> {
	@Query("select c from Contract c join fetch c.order o join fetch o.customer where c.id = :id")
	Optional<Contract> findWithOrderById(@Param("id") UUID id);


	List<Contract> findByOrderIdIn(Collection<UUID> orderIds);


	@Query(value = """
			select c from Contract c join fetch c.order o join fetch o.customer customer
			where (:status is null or c.status = :status)
				and (:orderId is null or o.id = :orderId)
				and (:customerId is null or customer.id = :customerId)
				and (:pattern is null
					or lower(customer.name) like :pattern escape '\\'
					or customer.phone like :pattern escape '\\'
					or lower(c.number) like :pattern escape '\\')
			""", countQuery = """
			select count(c) from Contract c join c.order o join o.customer customer
			where (:status is null or c.status = :status)
				and (:orderId is null or o.id = :orderId)
				and (:customerId is null or customer.id = :customerId)
				and (:pattern is null
					or lower(customer.name) like :pattern escape '\\'
					or customer.phone like :pattern escape '\\'
					or lower(c.number) like :pattern escape '\\')
			""")
	Page<Contract> search(@Param("status") ContractStatus status, @Param("orderId") UUID orderId,
			@Param("customerId") UUID customerId, @Param("pattern") String pattern, Pageable pageable);


	@Query(value = "select nextval('contract_number_seq')", nativeQuery = true)
	long nextNumber();
}
