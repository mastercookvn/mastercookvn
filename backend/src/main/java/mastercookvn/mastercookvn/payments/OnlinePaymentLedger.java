package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.ContractContent;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.payments.PaymentProvider.VerifiedPayment;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class OnlinePaymentLedger {
	private final JdbcTemplate jdbc;

	private final OnlinePaymentRequestRepository requests;

	private final PaymentAllocationPolicy policy;

	private final ContractContent content;

	public OnlinePaymentLedger(JdbcTemplate jdbc, OnlinePaymentRequestRepository requests,
			PaymentAllocationPolicy policy, ContractContent content) {
		this.jdbc = jdbc;
		this.requests = requests;
		this.policy = policy;
		this.content = content;
	}


	public void record(Contract contract, OnlinePaymentRequest request, VerifiedPayment event) {
		if (replayed(request, event)) {
			return;
		}
		if (event.amount().compareTo(request.amount()) != 0) {
			throw new PaymentValidationException("Số tiền SePay không khớp yêu cầu thanh toán.");
		}
		var transaction = receipt(contract, request,
				new Receipt(event.amount(), "SEPAY:" + event.reference(), event.occurredAt()));
		jdbc.update("""
				insert into sepay_payment_events(event_id,request_id,amount,bank_reference,occurred_at,transaction_id)
				values (?,?,?,?,?,?)
				""", event.eventId(), request.id(), event.amount(), event.reference(), event.occurredAt(), transaction);
		requests.complete(request.id(), transaction);
	}


	public UUID receipt(Contract contract, OnlinePaymentRequest request, Receipt receipt) {
		var transaction = UUID.randomUUID();
		jdbc.update("""
				insert into payment_transactions(id,contract_id,type,method,amount,status,reference_code,
				occurred_at,recorded_by_id) values (?,?,'PAYMENT','ONLINE',?,'SUCCEEDED',?,?,?)
				""", transaction, contract.getId(), receipt.amount(), receipt.reference(), receipt.occurredAt(),
				request.actor());
		recordAllocations(contract, request, transaction);
		return transaction;
	}

	public record Receipt(BigDecimal amount, String reference, java.time.OffsetDateTime occurredAt) {
	}


	private boolean replayed(OnlinePaymentRequest request, VerifiedPayment event) {
		var rows = jdbc.query("""
				select request_id,amount,bank_reference,occurred_at from sepay_payment_events where event_id = ?
				""",
				(row, index) -> row.getObject("request_id", UUID.class).equals(request.id())
						&& row.getBigDecimal("amount").compareTo(event.amount()) == 0
						&& row.getString("bank_reference").equals(event.reference())
						&& row.getObject("occurred_at", java.time.OffsetDateTime.class).toInstant()
								.equals(event.occurredAt().toInstant()),
				event.eventId());
		if (rows.isEmpty()) {
			return false;
		}
		if (!rows.getFirst()) {
			throw new PaymentConflictException("Nội dung giao dịch SePay đã ghi nhận không được thay đổi.");
		}
		return true;
	}


	private void recordAllocations(Contract contract, OnlinePaymentRequest request, UUID transaction) {
		var snapshot = content.decode(contract.getContentSnapshot());
		var required = policy.requiredByMeal(snapshot);
		boolean terminal = contract.getStatus() == ContractStatus.EXPIRED
				|| contract.getStatus() == ContractStatus.CANCELLED || contract.getStatus() == ContractStatus.COMPLETED;
		for (var allocation : requests.allocations(request.id())) {
			var received = policy.received(allocation.mealId());
			var position = policy.position(allocation.mealId(), required.get(allocation.mealId()));
			var deposit = position.required().subtract(received).max(BigDecimal.ZERO).min(allocation.amount());
			var id = UUID.randomUUID();
			jdbc.update(
					"""
							insert into payment_allocations(id,transaction_id,meal_id,amount,required_deposit_portion,prepayment_portion)
							values (?,?,?,?,?,?)
							""",
					id, transaction, allocation.mealId(), allocation.amount(), deposit,
					allocation.amount().subtract(deposit));
			var price = position.receivable();
			var refund = terminal
					? allocation.amount()
					: received.add(allocation.amount()).subtract(price).max(BigDecimal.ZERO).min(allocation.amount());
			if (refund.signum() > 0) {
				jdbc.update("""
						insert into payment_refund_obligations(allocation_id,amount,reason)
						values (?,?,'Tiền SePay về sau hết hạn hoặc vượt nghĩa vụ; không khôi phục giữ chỗ')
						""", id, refund);
			}
		}
	}
}
