package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class PaymentReceipts {
	private final ManualPayments manual;

	private final Refunds refunds;

	private final mastercookvn.mastercookvn.contracts.SettlementReconciliation settlements;

	public PaymentReceipts(ManualPayments manual, Refunds refunds,
			mastercookvn.mastercookvn.contracts.SettlementReconciliation settlements) {
		this.manual = manual;
		this.refunds = refunds;
		this.settlements = settlements;
	}


	public PaymentDtos.PaymentView payment(UUID contract, UUID key, PaymentDtos.ManualPaymentInput input) {
		return manual.record(contract, key, input);
	}


	public PaymentDtos.PaymentView refund(UUID contract, UUID key, PaymentDtos.RefundInput input) {
		var result = refunds.record(contract, key, input);
		settlements.contract(contract);
		return result;
	}


	public PageResponse<PaymentDtos.RefundDueView> due(UUID contract, PageQuery page) {
		return refunds.due(contract, page);
	}
}
