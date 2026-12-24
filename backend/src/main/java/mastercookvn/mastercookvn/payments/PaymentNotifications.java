package mastercookvn.mastercookvn.payments;

import mastercookvn.mastercookvn.payments.PaymentDtos.PaymentNotification;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class PaymentNotifications {
	private final PaymentProvider provider;

	private final VerifiedPaymentRecorder recorder;

	private final SePayGatewayCheckout gateway;

	public PaymentNotifications(PaymentProvider provider, VerifiedPaymentRecorder recorder,
			SePayGatewayCheckout gateway) {
		this.provider = provider;
		this.recorder = recorder;
		this.gateway = gateway;
	}


	public void notification(String authorization, PaymentNotification input) {
		if (gateway.enabled()) {
			throw new PaymentConflictException("Luồng chuyển khoản cũ đã tắt trong môi trường thanh toán mô phỏng.");
		}
		var verified = provider.verify(authorization, input);
		recorder.record(verified);
	}
}
