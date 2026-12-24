package mastercookvn.mastercookvn.payments;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mastercookvn.mastercookvn.api.ApiAccess;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile({"api", "api-review"})
@Tag(name = "06. Payments")
public class SePayGatewayController {
	private final ObjectProvider<SePayGatewayNotifications> notifications;

	public SePayGatewayController(ObjectProvider<SePayGatewayNotifications> notifications) {
		this.notifications = notifications;
	}


	@PostMapping("/api/v1/payments/sepay/sandbox/ipn")
	@Operation(operationId = "sePaySandboxIpn", summary = "Receive a SePay sandbox gateway IPN", description = "Requires the separate configured X-Secret-Key. Validates paid order and approved payment facts against a sandbox request. Returns success after atomic recording or an identical duplicate. Browser returns cannot record payments.")
	@ApiAccess(rules = "UC-HD-03; BR01; BR08; BR11")
	public PaymentDtos.PaymentAcknowledgement notification(
			@RequestHeader(value = "X-Secret-Key", required = false) String secret,
			@RequestBody SePayGatewayDtos.GatewayNotification notification) {
		var handler = notifications.getIfAvailable();
		if (handler == null) {
			throw new NotImplementedException();
		}
		handler.notification(secret, notification);
		return new PaymentDtos.PaymentAcknowledgement(true);
	}
}
