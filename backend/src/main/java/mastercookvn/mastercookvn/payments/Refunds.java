package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class Refunds {
	private final RefundContext context;

	private final RefundRecords records;

	private final RefundDue due;

	private final Validator validator;

	public Refunds(RefundContext context, RefundRecords records, RefundDue due, Validator validator) {
		this.context = context;
		this.records = records;
		this.due = due;
		this.validator = validator;
	}


	public PaymentDtos.PaymentView record(UUID contract, UUID key, PaymentDtos.RefundInput input) {
		context.authorize();
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new PaymentValidationException("Thông tin hoàn tiền không hợp lệ.");
		}
		context.validate(input);
		context.lock(contract);
		return records.record(contract, context.actor(), key, input);
	}


	public PageResponse<PaymentDtos.RefundDueView> due(UUID contract, PageQuery page) {
		return due.list(contract, page);
	}
}
