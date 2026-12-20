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

	public PaymentReceipts(ManualPayments manual, Refunds refunds) {
		this.manual = manual;
		this.refunds = refunds;
	}


	public PaymentDtos.PaymentView payment(UUID contract, UUID key, PaymentDtos.ManualPaymentInput input) {
		return manual.record(contract, key, input);
	}


	public PaymentDtos.PaymentView refund(UUID contract, UUID key, PaymentDtos.RefundInput input) {
		return refunds.record(contract, key, input);
	}


	public PageResponse<PaymentDtos.RefundDueView> due(UUID contract, PageQuery page) {
		return refunds.due(contract, page);
	}
}
