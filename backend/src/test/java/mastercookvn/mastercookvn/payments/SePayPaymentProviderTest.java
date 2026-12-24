package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import jakarta.validation.Validation;
import mastercookvn.mastercookvn.payments.PaymentDtos.PaymentNotification;
import org.junit.jupiter.api.Test;

class SePayPaymentProviderTest {
	@Test
	void generatedReferenceIsAcceptedInTheWebhookCode() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var provider = new SePayPaymentProvider(new SePayConfiguration("123456789", "MBBank", "test-only-key"),
					factory.getValidator());
			var request = provider.create(UUID.fromString("00000000-0000-0000-0000-000000000001"),
					new BigDecimal("100000"));
			var notification = new PaymentNotification(901L, "MBBank", "2026-12-24 11:20:04", "123456789",
					request.reference(), "Thanh toan " + request.reference(), "in", new BigDecimal("100000"),
					"BANK-901", BigDecimal.ZERO, null, "Test transfer");

			var verified = provider.verify("Apikey test-only-key", notification);

			assertThat(verified.requestCode()).isEqualTo("MTC0000000000000000000000001");
			assertThat(request.qrPayload()).contains("des=" + verified.requestCode());
		}
	}


	@Test
	void generatedReferenceIsExtractedFromContentWhenWebhookCodeIsMissing() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var provider = new SePayPaymentProvider(new SePayConfiguration("123456789", "MBBank", "test-only-key"),
					factory.getValidator());
			var request = provider.create(UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"),
					new BigDecimal("100000"));
			var notification = new PaymentNotification(902L, "MBBank", "2026-12-24 11:20:04", "123456789", null,
					"Thanh toan " + request.reference() + " don hang", "in", new BigDecimal("100000"), "BANK-902",
					BigDecimal.ZERO, null, "Test transfer");

			var verified = provider.verify("Apikey test-only-key", notification);

			assertThat(verified.requestCode()).isEqualTo(request.reference());
			assertThat(verified.amount()).isEqualByComparingTo("100000");
		}
	}
}
