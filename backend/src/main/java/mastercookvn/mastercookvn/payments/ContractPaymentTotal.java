package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.DomainTypes.PaymentTransactionKind;

/** Sum of the successful transactions of one kind for a contract. */
public record ContractPaymentTotal(UUID contractId, PaymentTransactionKind kind, BigDecimal amount) {
}
