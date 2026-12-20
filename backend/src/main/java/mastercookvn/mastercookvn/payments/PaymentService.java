package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

@Service
@org.springframework.context.annotation.Lazy
@org.springframework.context.annotation.Profile("!api-review")
public class PaymentService implements PaymentOperations {
	private final ManualPayments manualPayments;

	private final PaymentQueries queries;

	public PaymentService(@org.springframework.context.annotation.Lazy ManualPayments manualPayments,
			@org.springframework.context.annotation.Lazy PaymentQueries queries) {
		this.manualPayments = manualPayments;
		this.queries = queries;
	}


	@org.springframework.transaction.annotation.Transactional
	public PageResponse<PaymentView> transactions(PaymentFilter filter, PageQuery page) {
		return queries.transactions(filter, page);
	}


	public OnlinePaymentView online(UUID contractId, UUID idempotencyKey, OnlinePaymentInput request) {
		throw new NotImplementedException();
	}


	public OnlinePaymentView onlineStatus(UUID transactionId) {
		throw new NotImplementedException();
	}


	public void notification(String signature, PaymentNotification request) {
		throw new NotImplementedException();
	}


	@org.springframework.transaction.annotation.Transactional
	public PaymentView manual(UUID contractId, UUID idempotencyKey, ManualPaymentInput request) {
		return manualPayments.record(contractId, idempotencyKey, request);
	}


	public PaymentView refund(UUID contractId, UUID idempotencyKey, RefundInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<RefundDueView> refundDue(UUID contractId, PageQuery page) {
		throw new NotImplementedException();
	}
}
