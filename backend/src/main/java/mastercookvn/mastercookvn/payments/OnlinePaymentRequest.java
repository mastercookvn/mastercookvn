package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PaymentStatus;
import mastercookvn.mastercookvn.payments.PaymentDtos.OnlinePaymentView;

public record OnlinePaymentRequest(UUID id, UUID actor, UUID contract, UUID key, String fingerprint, BigDecimal amount,
		String code, String qrPayload, OffsetDateTime expiresAt, UUID transaction) {
	public OnlinePaymentView view(OffsetDateTime now) {
		var status = transaction != null
				? PaymentStatus.SUCCEEDED
				: expiresAt.isAfter(now) ? PaymentStatus.PENDING : PaymentStatus.FAILED;
		return new OnlinePaymentView(id, transaction, contract, amount, status, code, qrPayload,
				expiresAt.withOffsetSameInstant(java.time.ZoneOffset.UTC));
	}
}
