package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.payments.PaymentDtos.PaymentNotification;

public interface PaymentProvider {
	ProviderRequest create(UUID id, BigDecimal amount);


	VerifiedPayment verify(String authorization, PaymentNotification notification);

	record ProviderRequest(String reference, String qrPayload) {
	}

	record VerifiedPayment(long eventId, String requestCode, BigDecimal amount, String reference,
			OffsetDateTime occurredAt) {
	}
}
