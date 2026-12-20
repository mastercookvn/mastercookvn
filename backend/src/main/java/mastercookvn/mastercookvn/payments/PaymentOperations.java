package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

public interface PaymentOperations {
	PageResponse<PaymentView> transactions(PaymentFilter filter, PageQuery page);


	OnlinePaymentView online(UUID contractId, UUID key, OnlinePaymentInput request);


	OnlinePaymentView onlineStatus(UUID transactionId);


	PaymentAcknowledgement notification(String signature, PaymentNotification request);


	PaymentView manual(UUID contractId, UUID key, ManualPaymentInput request);


	PaymentView refund(UUID contractId, UUID key, RefundInput request);


	PageResponse<RefundDueView> refundDue(UUID contractId, PageQuery page);
}
