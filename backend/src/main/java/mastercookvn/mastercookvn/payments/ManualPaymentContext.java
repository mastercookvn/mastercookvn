package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.attachments.AttachmentReferences;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.ContractWorkflowRecords;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ManualPaymentContext {
	private final ContractWorkflowRecords records;

	private final BookingAccess access;

	private final AttachmentReferences attachments;

	private final BusinessClock clock;

	public ManualPaymentContext(ContractWorkflowRecords records, BookingAccess access, AttachmentReferences attachments,
			BusinessClock clock) {
		this.records = records;
		this.access = access;
		this.attachments = attachments;
		this.clock = clock;
	}


	public Contract lock(UUID id, PaymentDtos.ManualPaymentInput input) {
		access.require(Role.ACCOUNTANT);
		if (input.occurredAt().isAfter(clock.now())) {
			throw new PaymentValidationException("Thời điểm nhận tiền không được ở tương lai.");
		}
		if (input.evidenceAttachmentId() != null) {
			attachments.require(input.evidenceAttachmentId(), AttachmentPurpose.PAYMENT_EVIDENCE);
		}
		return records.lock(id);
	}


	public Account actor() {
		return access.actor();
	}
}
