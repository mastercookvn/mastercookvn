package mastercookvn.mastercookvn.payments;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentTransactionRepository extends EntityRepository<PaymentTransaction> {
	@Query("""
			select new mastercookvn.mastercookvn.payments.ContractPaymentTotal(t.contract.id, t.type, sum(t.amount))
			from PaymentTransaction t
			where t.contract.id in :contractIds
				and t.status = mastercookvn.mastercookvn.persistence.DomainTypes.PaymentStatus.SUCCEEDED
			group by t.contract.id, t.type
			""")
	List<ContractPaymentTotal> successfulTotals(@Param("contractIds") Collection<UUID> contractIds);
}
