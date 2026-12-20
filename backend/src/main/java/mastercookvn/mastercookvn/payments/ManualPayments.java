package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.contracts.ContractActivation;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ManualPayments {
	private final ManualPaymentContext context;

	private final ManualPaymentRecords records;

	private final ContractActivation activation;

	private final Validator validator;

	public ManualPayments(ManualPaymentContext context, ManualPaymentRecords records, ContractActivation activation,
			Validator validator) {
		this.context = context;
		this.records = records;
		this.activation = activation;
		this.validator = validator;
	}


	public PaymentDtos.PaymentView record(UUID contractId, UUID key, PaymentDtos.ManualPaymentInput input) {
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new PaymentValidationException("Thông tin thu tiền không hợp lệ.");
		}
		var contract = context.lock(contractId, input);
		var result = records.record(key, contract, context.actor(), input);
		activation.activateIfEligible(contractId);
		return result;
	}
}
