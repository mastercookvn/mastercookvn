package mastercookvn.mastercookvn.payments;

import mastercookvn.mastercookvn.contracts.ContractActivation;
import mastercookvn.mastercookvn.contracts.ContractWorkflowRecords;
import mastercookvn.mastercookvn.payments.PaymentProvider.VerifiedPayment;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class VerifiedPaymentRecorder {
	private final ContractWorkflowRecords contracts;

	private final OnlinePaymentRequestRepository requests;

	private final OnlinePaymentLedger ledger;

	private final ContractFunding activation;

	public VerifiedPaymentRecorder(ContractWorkflowRecords contracts, OnlinePaymentRequestRepository requests,
			OnlinePaymentLedger ledger, ContractFunding activation) {
		this.contracts = contracts;
		this.requests = requests;
		this.ledger = ledger;
		this.activation = activation;
	}


	@Transactional
	public void record(VerifiedPayment event) {
		var request = requests.find(event.requestCode())
				.orElseThrow(() -> new PaymentValidationException("Không tìm thấy mã yêu cầu SePay."));
		if (request.channel() != SePayGatewayDtos.PaymentChannel.LEGACY_BANK_TRANSFER) {
			throw new PaymentValidationException("Thông báo chuyển khoản không khớp loại yêu cầu.");
		}
		var contract = contracts.lock(request.contract());
		ledger.record(contract, request, event);
		activation.activateIfEligible(contract.getId());
	}
}
