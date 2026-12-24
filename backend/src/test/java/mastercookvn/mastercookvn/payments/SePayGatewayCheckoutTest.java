package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SePayGatewayCheckoutTest {
	private static final UUID REQUEST = UUID.fromString("11111111-1111-4111-8111-111111111111");

	@Test
	void createsOrderedSignedSandboxFormWithoutExposingSecrets() {
		var checkout = new SePayGatewayCheckout(configuration()).create(REQUEST, new BigDecimal("100000"));
		assertThat(checkout.action()).isEqualTo("https://pay-sandbox.sepay.vn/v1/checkout/init");
		assertThat(checkout.fields()).extracting(SePayGatewayDtos.CheckoutField::name).containsExactly("order_amount",
				"merchant", "currency", "operation", "order_description", "order_invoice_number", "success_url",
				"error_url", "cancel_url", "lang", "signature");
		assertThat(checkout.fields().get(0).value()).isEqualTo("100000");
		assertThat(checkout.fields().get(2).value()).isEqualTo("VND");
		assertThat(checkout.fields().get(3).value()).isEqualTo("PURCHASE");
		assertThat(checkout.fields().get(6).value())
				.isEqualTo("https://demo.example/payment-return?requestId=" + REQUEST + "&outcome=success");
		assertThat(checkout.fields().getLast().value()).isEqualTo("VcnQwGsyr+WUGaKT2wvN7Nwb+UoGBoelwXrgNJBDENc=");
		assertThat(checkout.toString()).doesNotContain("spsk_test_fixture", "ipn-fixture");
		assertThat(checkout)
				.isEqualTo(new SePayGatewayCheckout(configuration()).create(REQUEST, new BigDecimal("100000")));
	}


	@Test
	void rejectsLiveKeysAndMissingOrUnsafeConfiguration() {
		var config = configuration();
		for (var secret : new String[]{"", "spsk_live_never-allowed"}) {
			assertThatThrownBy(() -> new SePayGatewayCheckout(config.toBuilder().secretKey(secret).build())
					.create(REQUEST, BigDecimal.ONE)).isInstanceOf(IllegalStateException.class);
		}
		assertThatThrownBy(() -> new SePayGatewayCheckout(config.toBuilder().demoOnly(false).build()).create(REQUEST,
				BigDecimal.ONE)).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new SePayGatewayCheckout(config.toBuilder().frontendBaseUrl("javascript:bad").build())
				.create(REQUEST, BigDecimal.ONE)).isInstanceOf(IllegalStateException.class);
	}


	static SePayGatewayConfiguration configuration() {
		return SePayGatewayConfiguration.builder().enabled(true).demoOnly(true).merchantId("TEST_MERCHANT")
				.secretKey("spsk_test_fixture").ipnSecret("ipn-fixture").frontendBaseUrl("https://demo.example")
				.build();
	}
}
