package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;

@SpringBootTest(properties = {"app.sepay.gateway.enabled=true", "app.sepay.gateway.demo-only=true",
		"app.sepay.gateway.merchant-id=TEST_MERCHANT", "app.sepay.gateway.secret-key=spsk_test_fixture",
		"app.sepay.gateway.ipn-secret=ipn-fixture", "app.sepay.gateway.frontend-base-url=https://demo.example"})
class SePayGatewayIT extends ContractWorkflowFixture {
	@Autowired
	private SePayGatewayNotifications gateway;

	@Test
	void verifiedSuccessActivatesAndDuplicatesDoNotCollectAgain() {
		role("CUSTOMER");
		contracts.confirm(issued.id(),
				new mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation(true, issued.contentVersion()));
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		var event = event(request.providerReference());
		gateway.notification("ipn-fixture", event);
		gateway.notification("ipn-fixture", event);
		assertThat(payments.onlineStatus(request.requestId()).status())
				.isEqualTo(mastercookvn.mastercookvn.api.ApiTypes.PaymentStatus.SUCCEEDED);
		assertThat(payments.onlineStatus(request.requestId()).checkout()).isNull();
		assertThat(contracts.contract(issued.id()).paid()).isEqualByComparingTo("100000");
		assertThat(contracts.contract(issued.id()).status())
				.isEqualTo(mastercookvn.mastercookvn.api.ApiTypes.ContractStatus.ACTIVE);
		assertThat(jdbc.queryForObject("select count(*) from sepay_gateway_events where request_id = ?", Integer.class,
				request.requestId())).isEqualTo(1);
	}


	@Test
	void mismatchedAmountReferenceAndLegacyNotificationsCannotCollect() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		assertThatThrownBy(() -> gateway.notification("ipn-fixture", event("unknown")))
				.isInstanceOf(PaymentValidationException.class);
		var wrongAmount = SePayGatewayVerifierTest.payload(SePayGatewayVerifierTest.body()
				.replace("MCSB11111111111141118111111111111111", request.providerReference())
				.replace("100000", "99999"));
		assertThatThrownBy(() -> gateway.notification("ipn-fixture", wrongAmount))
				.isInstanceOf(PaymentValidationException.class);
		assertThatThrownBy(() -> payments.notification("Apikey any", null))
				.isInstanceOf(PaymentConflictException.class);
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
	}


	@Test
	void latePaymentRetainsRefundWithoutRestoringHolds() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		expireAtBoundary();
		gateway.notification("ipn-fixture", event(request.providerReference()));
		assertThat(contracts.contract(issued.id()).status())
				.isEqualTo(mastercookvn.mastercookvn.api.ApiTypes.ContractStatus.EXPIRED);
		assertThat(jdbc.queryForObject("""
				select sum(o.amount) from payment_refund_obligations o
				join payment_allocations a on a.id=o.allocation_id
				join payment_transactions t on t.id=a.transaction_id where t.contract_id=?
				""", BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
	}


	private SePayGatewayDtos.GatewayNotification event(String reference) {
		return SePayGatewayVerifierTest
				.payload(SePayGatewayVerifierTest.body().replace("MCSB11111111111141118111111111111111", reference));
	}


	@Test
	void changedReplayOrSecondTransactionCannotCollectAgain() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		var body = SePayGatewayVerifierTest.body().replace("MCSB11111111111141118111111111111111",
				request.providerReference());
		gateway.notification("ipn-fixture", SePayGatewayVerifierTest.payload(body));
		assertThatThrownBy(() -> gateway.notification("ipn-fixture",
				SePayGatewayVerifierTest.payload(body.replace("2025-09-29 15:31:22", "2025-09-29 15:31:23"))))
				.isInstanceOf(PaymentConflictException.class);
		assertThatThrownBy(() -> gateway.notification("ipn-fixture",
				SePayGatewayVerifierTest
						.payload(body.replace("384c66dd-41e6-4316-a544-b4141682595c", UUID.randomUUID().toString())
								.replace("68da43da2d9de", "different-transaction"))))
				.isInstanceOf(PaymentConflictException.class);
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where contract_id = ?",
				BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
	}


	@Test
	void createsSandboxRequestAndReplaysWithoutChangingAllocations() {
		role("CUSTOMER");
		var key = UUID.randomUUID();
		var request = payments.online(issued.id(), key, new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		assertThat(request.checkout().action()).isEqualTo("https://pay-sandbox.sepay.vn/v1/checkout/init");
		assertThat(request.qrPayload()).isNull();
		assertThat(payments.online(issued.id(), key, new OnlinePaymentInput(new BigDecimal("100000"), null, null)))
				.isEqualTo(request);
		assertThat(jdbc.queryForObject("select channel from online_payment_requests where id = ?", String.class,
				request.requestId())).isEqualTo("SEPAY_SANDBOX");
		assertThat(jdbc.queryForObject("select sum(amount) from online_payment_allocations where request_id = ?",
				BigDecimal.class, request.requestId())).isEqualByComparingTo("100000");
		jdbc.update("update online_payment_requests set expires_at = ? where id = ?", NOW, request.requestId());
		assertThat(payments.onlineStatus(request.requestId()).checkout()).isNull();
	}


	@Test
	void legacyPendingRequestsAreNotConvertedToCheckout() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		jdbc.update("update online_payment_requests set channel = 'LEGACY_BANK_TRANSFER' where id = ?",
				request.requestId());
		assertThat(payments.onlineStatus(request.requestId()).checkout()).isNull();
	}
}
