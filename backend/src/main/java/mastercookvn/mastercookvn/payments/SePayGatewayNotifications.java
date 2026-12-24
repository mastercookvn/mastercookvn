package mastercookvn.mastercookvn.payments;

import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class SePayGatewayNotifications {
	private final SePayGatewayVerifier verifier;

	private final SePayGatewayRecorder recorder;

	public SePayGatewayNotifications(SePayGatewayVerifier verifier, SePayGatewayRecorder recorder) {
		this.verifier = verifier;
		this.recorder = recorder;
	}


	public void notification(String secret, SePayGatewayDtos.GatewayNotification notification) {
		recorder.record(verifier.verify(secret, notification));
	}
}
