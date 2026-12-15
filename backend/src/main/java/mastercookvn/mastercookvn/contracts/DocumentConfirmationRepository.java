package mastercookvn.mastercookvn.contracts;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;

public interface DocumentConfirmationRepository extends EntityRepository<DocumentConfirmation> {
	Optional<DocumentConfirmation> findByContractId(UUID contractId);
}
