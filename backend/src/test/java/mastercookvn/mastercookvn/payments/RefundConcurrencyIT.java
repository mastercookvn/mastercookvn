package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.assertThat;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import org.junit.jupiter.api.Test;

class RefundConcurrencyIT extends CommittedContractWorkflowFixture {
	private UUID evidence;

	@Test
	void concurrentRefundsCannotOverRefund() throws Exception {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("200000"), ManualPaymentMethod.CASH, NOW,
						"PAID-" + UUID.randomUUID(), null, issued.issuedMeals().stream()
								.map(item -> new AllocationInput(item.mealId(), new BigDecimal("100000"))).toList()));
		var meal = issued.issuedMeals().getFirst().mealId();
		role("CUSTOMER");
		var cancellation = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(meal), "Hủy"));
		contracts.confirmCancellation(cancellation.id(), UUID.randomUUID());
		evidence = UUID.randomUUID();
		jdbc.update(
				"""
						insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at,purpose)
						values (?,?,'refund.png','image/png',10,?,?,'REFUND_EVIDENCE')
						""",
				evidence, "refund-race/" + evidence, ACTOR, NOW);
		commitFixture();
		var outcomes = race(() -> attempt(meal), () -> attempt(meal));
		assertThat(outcomes).containsExactlyInAnyOrder("REFUNDED", "INSUFFICIENT");
		assertThat(jdbc.queryForObject("""
				select sum(amount) from payment_transactions where contract_id = ? and type = 'REFUND'
				""", BigDecimal.class, issued.id())).isEqualByComparingTo("40000");
		role("ACCOUNTANT");
		assertThat(
				payments.refundDue(issued.id(), new PageQuery(null, null, null)).items().getFirst().outstandingRefund())
				.isEqualByComparingTo("10000");
	}


	private String attempt(UUID meal) {
		role("ACCOUNTANT");
		try {
			payments.refund(issued.id(), UUID.randomUUID(),
					new RefundInput(new BigDecimal("40000"), ManualPaymentMethod.CASH, NOW,
							"REFUND-" + UUID.randomUUID(), evidence,
							List.of(new AllocationInput(meal, new BigDecimal("40000")))));
			return "REFUNDED";
		} catch (PaymentConflictException expected) {
			assertThat(expected.getMessage()).contains("Số hoàn vượt");
			return "INSUFFICIENT";
		}
	}


	@Override
	protected void removeEvidence() {
		jdbc.update("delete from attachments where id = ?", evidence);
	}
}
