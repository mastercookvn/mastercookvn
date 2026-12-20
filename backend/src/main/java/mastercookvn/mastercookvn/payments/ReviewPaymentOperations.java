package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("api-review")
public class ReviewPaymentOperations implements PaymentOperations {
	public PageResponse<PaymentView> transactions(PaymentFilter filter, PageQuery page) {
		throw new NotImplementedException();
	}


	public OnlinePaymentView online(UUID contractId, UUID key, OnlinePaymentInput request) {
		throw new NotImplementedException();
	}


	public OnlinePaymentView onlineStatus(UUID transactionId) {
		throw new NotImplementedException();
	}


	public PaymentAcknowledgement notification(String signature, PaymentNotification request) {
		throw new NotImplementedException();
	}


	public PaymentView manual(UUID contractId, UUID key, ManualPaymentInput request) {
		throw new NotImplementedException();
	}


	public PaymentView refund(UUID contractId, UUID key, RefundInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<RefundDueView> refundDue(UUID contractId, PageQuery page) {
		throw new NotImplementedException();
	}
}
