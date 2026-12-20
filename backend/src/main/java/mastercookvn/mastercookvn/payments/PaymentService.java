package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

@Service
@org.springframework.context.annotation.Lazy
@org.springframework.context.annotation.Profile("!api-review")
public class PaymentService implements PaymentOperations {
	private final PaymentReceipts receipts;

	private final PaymentQueries queries;

	private final OnlinePayments onlinePayments;

	private final PaymentNotifications notifications;

	public PaymentService(@org.springframework.context.annotation.Lazy PaymentReceipts receipts,
			@org.springframework.context.annotation.Lazy PaymentQueries queries,
			@org.springframework.context.annotation.Lazy OnlinePayments onlinePayments,
			@org.springframework.context.annotation.Lazy PaymentNotifications notifications) {
		this.receipts = receipts;
		this.queries = queries;
		this.onlinePayments = onlinePayments;
		this.notifications = notifications;
	}


	@org.springframework.transaction.annotation.Transactional
	public PageResponse<PaymentView> transactions(PaymentFilter filter, PageQuery page) {
		return queries.transactions(filter, page);
	}


	@org.springframework.transaction.annotation.Transactional
	public OnlinePaymentView online(UUID contractId, UUID idempotencyKey, OnlinePaymentInput request) {
		return onlinePayments.create(contractId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public OnlinePaymentView onlineStatus(UUID transactionId) {
		return onlinePayments.status(transactionId);
	}


	public PaymentAcknowledgement notification(String signature, PaymentNotification request) {
		notifications.notification(signature, request);
		return new PaymentAcknowledgement(true);
	}


	@org.springframework.transaction.annotation.Transactional
	public PaymentView manual(UUID contractId, UUID idempotencyKey, ManualPaymentInput request) {
		return receipts.payment(contractId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public PaymentView refund(UUID contractId, UUID idempotencyKey, RefundInput request) {
		return receipts.refund(contractId, idempotencyKey, request);
	}


	@org.springframework.transaction.annotation.Transactional
	public PageResponse<RefundDueView> refundDue(UUID contractId, PageQuery page) {
		return receipts.due(contractId, page);
	}
}
