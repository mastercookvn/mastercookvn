package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class OnlinePayments {
	private final OnlineRequestContext context;

	private final OnlinePaymentRequestRepository requests;

	private final OnlineRequestPolicy policy;

	private final JsonMapper json;

	public OnlinePayments(OnlineRequestContext context, OnlinePaymentRequestRepository requests,
			OnlineRequestPolicy policy, JsonMapper json) {
		this.context = context;
		this.requests = requests;
		this.policy = policy;
		this.json = json;
	}


	public OnlinePaymentView create(UUID contractId, UUID key, OnlinePaymentInput input) {
		if (key == null) {
			throw new PaymentValidationException("Thiếu khóa yêu cầu thanh toán.");
		}
		var contract = context.customerContract(contractId);
		var actor = context.actor();
		var fingerprint = fingerprint(contractId, input);
		var replay = requests.find(actor, key);
		if (replay.isPresent()) {
			if (!fingerprint.equals(replay.get().fingerprint())) {
				throw new PaymentConflictException("Nội dung không khớp khóa yêu cầu thanh toán.");
			}
			return replay.get().view(context.now());
		}
		var allocations = policy.allocations(contract, input);
		var id = UUID.randomUUID();
		var provider = policy.create(id, input.amount());
		var request = new OnlinePaymentRequest(id, actor, contractId, key, fingerprint, input.amount(),
				provider.reference(), provider.qrPayload(), context.now().plusMinutes(policy.validityMinutes(contract)),
				null);
		requests.save(request, allocations);
		return request.view(context.now());
	}


	public OnlinePaymentView status(UUID id) {
		var request = requests.find(id)
				.orElseThrow(() -> new PaymentValidationException("Không tìm thấy yêu cầu thanh toán."));
		context.readable(request.contract());
		return requests.find(id).orElseThrow().view(context.now());
	}


	private String fingerprint(UUID contract, OnlinePaymentInput input) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest((contract + ":" + json.writeValueAsString(input)).getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}
}
