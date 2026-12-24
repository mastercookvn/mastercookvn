package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.SePayGatewayDtos.*;

import mastercookvn.mastercookvn.contracts.ContractWorkflowRecords;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class SePayGatewayRecorder {
	private final ContractWorkflowRecords contracts;

	private final OnlinePaymentRequestRepository requests;

	private final OnlinePaymentLedger ledger;

	private final ContractFunding funding;

	public SePayGatewayRecorder(ContractWorkflowRecords contracts, OnlinePaymentRequestRepository requests,
			OnlinePaymentLedger ledger, ContractFunding funding) {
		this.contracts = contracts;
		this.requests = requests;
		this.ledger = ledger;
		this.funding = funding;
	}


	@Transactional
	public void record(VerifiedGatewayPayment event) {
		var original = requests.find(event.invoice())
				.orElseThrow(() -> new PaymentValidationException("Không tìm thấy yêu cầu thanh toán SePay."));
		var contract = contracts.lock(original.contract());
		var request = requests.find(original.id()).orElseThrow();
		if (request.channel() != PaymentChannel.SEPAY_SANDBOX || request.amount().compareTo(event.amount()) != 0) {
			throw new PaymentValidationException("Môi trường hoặc số tiền SePay không khớp yêu cầu.");
		}
		if (requests.gatewayReplay(request, event)) {
			return;
		}
		if (request.transaction() != null) {
			throw new PaymentConflictException("Yêu cầu thanh toán đã được ghi nhận.");
		}
		var transaction = ledger.receipt(contract, request, new OnlinePaymentLedger.Receipt(event.amount(),
				"SEPAY_SANDBOX:" + event.transactionCode(), event.occurredAt()));
		requests.saveGatewayEvent(request.id(), event, transaction);
		requests.complete(request.id(), transaction);
		funding.activateIfEligible(contract.getId());
	}


}
