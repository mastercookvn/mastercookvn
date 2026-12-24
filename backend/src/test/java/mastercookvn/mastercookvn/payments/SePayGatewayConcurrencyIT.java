package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.Callable;
import mastercookvn.mastercookvn.contracts.CommittedContractWorkflowFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"app.sepay.gateway.enabled=true", "app.sepay.gateway.demo-only=true",
		"app.sepay.gateway.merchant-id=TEST_MERCHANT", "app.sepay.gateway.secret-key=spsk_test_fixture",
		"app.sepay.gateway.ipn-secret=ipn-fixture", "app.sepay.gateway.frontend-base-url=https://demo.example"})
class SePayGatewayConcurrencyIT extends CommittedContractWorkflowFixture {
	@Autowired
	private SePayGatewayNotifications gateway;

	@Test
	void concurrentGatewayDeliveriesRecordOneReceipt() throws Exception {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new PaymentDtos.OnlinePaymentInput(new BigDecimal("100000"), null, null));
		var event = SePayGatewayVerifierTest.payload(SePayGatewayVerifierTest.body()
				.replace("MCSB11111111111141118111111111111111", request.providerReference()));
		commitFixture();
		Callable<UUID> receive = () -> {
			gateway.notification("ipn-fixture", event);
			return request.requestId();
		};
		race(receive, receive);
		assertThat(jdbc.queryForObject("select count(*) from sepay_gateway_events where request_id = ?", Integer.class,
				request.requestId())).isEqualTo(1);
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where contract_id = ?",
				BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
	}
}
