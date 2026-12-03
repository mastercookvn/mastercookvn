package mastercookvn.mastercookvn.payments;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

@Service
public class PaymentService {
	public PageResponse<PaymentView> transactions(UUID contractId, TransactionKind kind, PaymentStatus status,
			LocalDate from, LocalDate to, PageQuery page) {
		throw new NotImplementedException();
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


	public PaymentView manual(UUID contractId, UUID idempotencyKey, ManualPaymentInput request) {
		throw new NotImplementedException();
	}


	public PaymentView refund(UUID contractId, UUID idempotencyKey, RefundInput request) {
		throw new NotImplementedException();
	}


	public PageResponse<RefundDueView> refundDue(UUID contractId, PageQuery page) {
		throw new NotImplementedException();
	}
}
