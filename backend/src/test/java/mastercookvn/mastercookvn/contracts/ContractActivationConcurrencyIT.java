package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.assertThat;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.Test;

class ContractActivationConcurrencyIT extends CommittedContractWorkflowFixture {
	@Test
	void concurrentConfirmationAndPaymentActivateExactlyOnce() throws Exception {
		commitFixture();
		race(() -> {
			role("CUSTOMER");
			return contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion())).id();
		}, () -> {
			role("ACCOUNTANT");
			return payments.manual(issued.id(), UUID.randomUUID(), deposit("race-" + UUID.randomUUID())).id();
		});
		assertThat(jdbc.queryForObject("select status from contracts where id = ?", String.class, issued.id()))
				.isEqualTo("ACTIVE");
		assertThat(jdbc.queryForObject("select count(*) from document_confirmations where contract_id = ?",
				Integer.class, issued.id())).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select count(*) from equipment_reservations r join meals m on m.id = r.meal_id
				where m.order_id = ? and r.status = 'CONFIRMED'
				""", Integer.class, issued.orderId())).isEqualTo(2);
	}


	@Test
	void concurrentManualReplayCommitsOneReceiptAndAllocationSet() throws Exception {
		var key = UUID.randomUUID();
		var input = deposit("replay-" + UUID.randomUUID());
		commitFixture();
		Callable<UUID> receive = () -> {
			role("ACCOUNTANT");
			return payments.manual(issued.id(), key, input).id();
		};
		var ids = race(receive, receive);
		assertThat(ids.getFirst()).isEqualTo(ids.getLast());
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where contract_id = ?",
				BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
		assertThat(jdbc.queryForObject("select count(*) from payment_allocations where transaction_id = ?",
				Integer.class, ids.getFirst())).isEqualTo(2);
	}
}
