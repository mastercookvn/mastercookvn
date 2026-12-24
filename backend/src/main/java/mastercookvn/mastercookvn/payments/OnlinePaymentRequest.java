package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PaymentStatus;
import mastercookvn.mastercookvn.payments.PaymentDtos.OnlinePaymentView;

@lombok.Builder(toBuilder = true)
public record OnlinePaymentRequest(UUID id, UUID actor, UUID contract, UUID key, String fingerprint, BigDecimal amount,
		String code, String qrPayload, OffsetDateTime expiresAt, UUID transaction,
		SePayGatewayDtos.PaymentChannel channel) {
	public OnlinePaymentView view(OffsetDateTime now) {
		var status = transaction != null
				? PaymentStatus.SUCCEEDED
				: expiresAt.isAfter(now) ? PaymentStatus.PENDING : PaymentStatus.FAILED;
		return OnlinePaymentView.builder().requestId(id).transactionId(transaction).contractId(contract).amount(amount)
				.status(status).providerReference(code)
				.qrPayload(channel == SePayGatewayDtos.PaymentChannel.SEPAY_SANDBOX ? null : qrPayload)
				.expiresAt(expiresAt.withOffsetSameInstant(java.time.ZoneOffset.UTC)).build();
	}
}
