package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class OnlineRequestPolicy {
	private final OnlineAllocationPlan allocations;

	private final PaymentProvider provider;

	private final Validator validator;

	private final SePayGatewayCheckout gateway;

	public OnlineRequestPolicy(OnlineAllocationPlan allocations, PaymentProvider provider, Validator validator,
			SePayGatewayCheckout gateway) {
		this.allocations = allocations;
		this.provider = provider;
		this.validator = validator;
		this.gateway = gateway;
	}


	public List<AllocationInput> allocations(Contract contract, OnlinePaymentInput input) {
		validateInput(contract, input);
		return allocations.allocate(contract, input);
	}


	private void validateInput(Contract contract, OnlinePaymentInput input) {
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new PaymentValidationException("Yêu cầu thanh toán không hợp lệ.");
		}
		if (contract.getStatus() != ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT
				&& contract.getStatus() != ContractStatus.ACTIVE) {
			throw new PaymentConflictException("Hợp đồng không còn nhận yêu cầu thanh toán mới.");
		}
	}


	public CreatedRequest create(UUID id, BigDecimal amount) {
		if (gateway.enabled()) {
			gateway.requireConfiguration();
			return new CreatedRequest(gateway.reference(id), "", SePayGatewayDtos.PaymentChannel.SEPAY_SANDBOX);
		}
		var legacy = provider.create(id, amount);
		return new CreatedRequest(legacy.reference(), legacy.qrPayload(),
				SePayGatewayDtos.PaymentChannel.LEGACY_BANK_TRANSFER);
	}


	public OnlinePaymentView view(OnlinePaymentRequest request, java.time.OffsetDateTime now) {
		var view = request.view(now);
		if (!gateway.enabled()) {
			return request.channel() == SePayGatewayDtos.PaymentChannel.SEPAY_SANDBOX
					? view.toBuilder().checkout(null).qrPayload(null).build()
					: view;
		}
		var checkout = request.channel() == SePayGatewayDtos.PaymentChannel.SEPAY_SANDBOX
				&& view.status() == mastercookvn.mastercookvn.api.ApiTypes.PaymentStatus.PENDING
						? gateway.create(request.id(), request.amount())
						: null;
		return view.toBuilder().qrPayload(null).checkout(checkout).build();
	}

	public record CreatedRequest(String reference, String qrPayload, SePayGatewayDtos.PaymentChannel channel) {
	}


	public int validityMinutes(Contract contract) {
		return allocations.validityMinutes(contract);
	}
}
