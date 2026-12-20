package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.Callable;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"app.sepay.account-number=123456789", "app.sepay.bank=MBBank",
		"app.sepay.webhook-api-key=local-test-only-sepay-key-not-a-real-secret"})
class OnlinePaymentConcurrencyIT extends CommittedContractWorkflowFixture {
	@Test
	void replayedAndConcurrentNotificationsRecordOnce() throws Exception {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		var event = new PaymentNotification(701L, "MBBank", "2027-01-02 01:00:00", "123456789",
				request.providerReference(), request.providerReference(), "in", new BigDecimal("100000"),
				"BANK-CONCURRENT-701", null, null, null);
		commitFixture();
		Callable<UUID> receive = () -> {
			payments.notification("Apikey local-test-only-sepay-key-not-a-real-secret", event);
			return request.requestId();
		};
		race(receive, receive);
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where contract_id = ?",
				BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
		assertThat(jdbc.queryForObject("select count(*) from sepay_payment_events where request_id = ?", Integer.class,
				request.requestId())).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select count(*) from payment_allocations a join payment_transactions t on t.id = a.transaction_id
				where t.contract_id = ?
				""", Integer.class, issued.id())).isEqualTo(2);
	}
}
