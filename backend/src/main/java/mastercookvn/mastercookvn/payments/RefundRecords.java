package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class RefundRecords {
	private final RefundRequests requests;

	private final RefundBalances balances;

	private final JdbcTemplate jdbc;

	private final PaymentReadModels views;

	public RefundRecords(RefundRequests requests, RefundBalances balances, JdbcTemplate jdbc, PaymentReadModels views) {
		this.requests = requests;
		this.balances = balances;
		this.jdbc = jdbc;
		this.views = views;
	}


	public PaymentView record(UUID contract, UUID actor, UUID key, RefundInput input) {
		var replay = requests.claim(actor, key, contract, input);
		if (replay != null) {
			return views.view(replay);
		}
		requireAllocations(contract, input);
		var reference = input.referenceCode().strip();
		if (jdbc.queryForObject("select count(*) from payment_transactions where reference_code = ?", Integer.class,
				reference) != 0) {
			throw new PaymentConflictException("Mã chứng từ đã được ghi nhận.");
		}
		var id = UUID.randomUUID();
		jdbc.update("""
				insert into payment_transactions(id,contract_id,type,method,amount,status,reference_code,
					occurred_at,recorded_by_id,evidence_attachment_id)
				values (?,?,'REFUND',?,?,'SUCCEEDED',?,?,?,?)
				""", id, contract, input.method().name(), input.amount(), reference, input.occurredAt(), actor,
				input.evidenceAttachmentId());
		for (var allocation : input.allocations()) {
			jdbc.update(
					"""
							insert into payment_allocations(id,transaction_id,meal_id,amount,required_deposit_portion,prepayment_portion)
							values (?,?,?,?,0,?)
							""",
					UUID.randomUUID(), id, allocation.mealId(), allocation.amount(), allocation.amount());
		}
		requests.complete(actor, key, id);
		return views.view(id);
	}


	private void requireAllocations(UUID contract, RefundInput input) {
		var sum = input.allocations().stream().map(AllocationInput::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (sum.compareTo(input.amount()) != 0) {
			throw new PaymentValidationException("Tổng phân bổ phải bằng số tiền hoàn.");
		}
		var seen = new HashSet<UUID>();
		for (var allocation : input.allocations()) {
			if (!seen.add(allocation.mealId()) || !balances.belongs(contract, allocation.mealId())) {
				throw new PaymentValidationException("Bữa hoàn phải thuộc hợp đồng và không được trùng.");
			}
			if (allocation.amount().compareTo(balances.due(contract, allocation.mealId())) > 0) {
				throw new PaymentConflictException("Số hoàn vượt số còn phải hoàn của bữa.");
			}
		}
	}
}
