package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.*;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.json.JsonMapper;

class SePayGatewayVerifierTest {
	private final SePayGatewayVerifier verifier = new SePayGatewayVerifier(SePayGatewayCheckoutTest.configuration());

	@Test
	void verifiesDocumentedNestedPayloadAndPreservesGatewayIdentities() {
		var event = verifier.verify("ipn-fixture", payload(body()));
		assertThat(event.invoice()).isEqualTo("MCSB11111111111141118111111111111111");
		assertThat(event.amount()).isEqualByComparingTo("100000");
		assertThat(event.transactionCode()).isEqualTo("68da43da2d9de");
		assertThat(event.occurredAt().toString()).isEqualTo("2025-09-29T15:31:22+07:00");
	}


	@Test
	void rejectsMissingOrWrongAuthenticationBeforeReadingPayload() {
		assertThatThrownBy(() -> verifier.verify(null, null)).isInstanceOf(BadCredentialsException.class);
		assertThatThrownBy(() -> verifier.verify("wrong", payload(body()))).isInstanceOf(BadCredentialsException.class);
	}


	@Test
	void rejectsNonPaymentAndMismatchedCurrencyAndStatus() {
		for (var pair : new String[][]{{"ORDER_PAID", "TRANSACTION_VOID"}, {"CAPTURED", "CANCELLED"},
				{"APPROVED", "DECLINED"}, {"PAYMENT", "REFUND"}, {"VND", "USD"}, {"68da43da2d9de", ""}}) {
			assertThatThrownBy(() -> verifier.verify("ipn-fixture", payload(body().replace(pair[0], pair[1]))))
					.isInstanceOf(PaymentValidationException.class);
		}
	}


	@Test
	void rejectsAndLogsBothAmountsWhenTheyDiffer() {
		var notification = payload(
				body().replace("\"transaction_amount\":\"100000\"", "\"transaction_amount\":\"99999\""));
		var logger = (Logger) LoggerFactory.getLogger(SePayGatewayVerifier.class);
		var originalLevel = logger.getLevel();
		var messages = new ListAppender<ILoggingEvent>();
		messages.start();
		logger.setLevel(Level.WARN);
		logger.addAppender(messages);
		try {
			assertThatThrownBy(() -> verifier.verify("ipn-fixture", notification))
					.isInstanceOf(PaymentValidationException.class);
			assertThat(messages.list).singleElement().satisfies(event -> {
				assertThat(event.getLevel()).isEqualTo(Level.WARN);
				assertThat(event.getFormattedMessage()).contains("order_amount=100000", "transaction_amount=99999")
						.doesNotContain("ipn-fixture");
			});
		} finally {
			logger.detachAppender(messages);
			logger.setLevel(originalLevel);
			messages.stop();
		}
	}


	static SePayGatewayDtos.GatewayNotification payload(String body) {
		return JsonMapper.builder().build().readValue(body, SePayGatewayDtos.GatewayNotification.class);
	}


	static String body() {
		return """
				{"timestamp":1759134682,"notification_type":"ORDER_PAID",
				"order":{"id":"e2c195be-c721-47eb-b323-99ab24e52d85","order_id":"NQD-68DA43D73C1A5",
				"order_status":"CAPTURED","order_currency":"VND","order_amount":"100000.00",
				"order_invoice_number":"MCSB11111111111141118111111111111111",
				"custom_data":[],"user_agent":"browser","ip_address":"127.0.0.1","order_description":"Test"},
				"transaction":{"id":"384c66dd-41e6-4316-a544-b4141682595c","payment_method":"BANK_TRANSFER",
				"transaction_id":"68da43da2d9de","transaction_type":"PAYMENT",
				"transaction_date":"2025-09-29 15:31:22","transaction_status":"APPROVED",
				"transaction_amount":"100000","transaction_currency":"VND","authentication_status":"AUTHENTICATION_SUCCESSFUL",
				"card_number":null},"customer":null,"agreement":null}
				""";
	}
}
