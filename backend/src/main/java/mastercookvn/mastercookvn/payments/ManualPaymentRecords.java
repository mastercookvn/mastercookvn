package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ManualPaymentRecords {
	private final JdbcTemplate jdbc;

	private final PaymentReadModels views;

	private final PaymentAllocationPolicy policy;

	private final PaymentReceiptRequests requests;

	public ManualPaymentRecords(JdbcTemplate jdbc, PaymentReadModels views, PaymentAllocationPolicy policy,
			PaymentReceiptRequests requests) {
		this.jdbc = jdbc;
		this.views = views;
		this.policy = policy;
		this.requests = requests;
	}


	public PaymentView record(UUID key, Contract contract, Account actor, ManualPaymentInput input) {
		var replay = requests.claim(actor.getId(), key, contract.getId(), input);
		if (replay != null) {
			return views.view(replay);
		}
		var reference = input.referenceCode().strip();
		Integer exists = jdbc.queryForObject("select count(*) from payment_transactions where reference_code = ?",
				Integer.class, reference);
		if (exists != 0) {
			throw new PaymentConflictException("Mã chứng từ đã được ghi nhận.");
		}
		if (contract.getStatus() == ContractStatus.CANCELLED || contract.getStatus() == ContractStatus.COMPLETED) {
			throw new PaymentConflictException("Hợp đồng không còn khoản thu theo luồng này.");
		}
		var allocations = policy.classify(contract, input);
		var id = UUID.randomUUID();
		jdbc.update("""
				insert into payment_transactions(id,contract_id,type,method,amount,status,reference_code,
				occurred_at,recorded_by_id,evidence_attachment_id)
				values (?,?,'PAYMENT',?,?,'SUCCEEDED',?,?,?,?)
				""", id, contract.getId(), input.method().name(), input.amount(), reference, input.occurredAt(),
				actor.getId(), input.evidenceAttachmentId());
		for (var allocation : allocations) {
			var allocationId = UUID.randomUUID();
			jdbc.update(
					"""
							insert into payment_allocations(id,transaction_id,meal_id,amount,required_deposit_portion,prepayment_portion)
							values (?,?,?,?,?,?)
							""",
					allocationId, id, allocation.mealId(), allocation.amount(), allocation.requiredDepositPortion(),
					allocation.prepaymentPortion());
			if (contract.getStatus() == ContractStatus.EXPIRED) {
				jdbc.update("""
						insert into payment_refund_obligations(allocation_id,amount,reason)
						values (?,?,'Hợp đồng hết hạn; không khôi phục giữ chỗ')
						""", allocationId, allocation.amount());
			}
		}
		requests.complete(actor.getId(), key, id);
		return views.view(id);
	}
}
