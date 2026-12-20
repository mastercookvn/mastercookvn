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

	public PaymentNotifications(PaymentProvider provider, VerifiedPaymentRecorder recorder) {
		this.provider = provider;
		this.recorder = recorder;
	}


	public void notification(String authorization, PaymentNotification input) {
		var verified = provider.verify(authorization, input);
		recorder.record(verified);
	}
}
