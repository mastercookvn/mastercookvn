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

	public OnlineRequestPolicy(OnlineAllocationPlan allocations, PaymentProvider provider, Validator validator) {
		this.allocations = allocations;
		this.provider = provider;
		this.validator = validator;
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
		if (input.addendumId() != null) {
			throw new PaymentValidationException("Phụ lục chưa được hỗ trợ trong luồng thanh toán này.");
		}
	}


	public PaymentProvider.ProviderRequest create(UUID id, BigDecimal amount) {
		return provider.create(id, amount);
	}


	public int validityMinutes(Contract contract) {
		return allocations.validityMinutes(contract);
	}
}
