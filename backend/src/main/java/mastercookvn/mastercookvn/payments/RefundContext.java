package mastercookvn.mastercookvn.payments;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import mastercookvn.mastercookvn.attachments.AttachmentReferences;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.contracts.ContractWorkflowRecords;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class RefundContext {
	private final ContractWorkflowRecords contracts;

	private final BookingAccess access;

	private final AttachmentReferences attachments;

	private final BusinessClock clock;

	public RefundContext(ContractWorkflowRecords contracts, BookingAccess access, AttachmentReferences attachments,
			BusinessClock clock) {
		this.contracts = contracts;
		this.access = access;
		this.attachments = attachments;
		this.clock = clock;
	}


	public void authorize() {
		access.require(Role.ACCOUNTANT);
	}


	public void lock(UUID contract) {
		authorize();
		contracts.lock(contract);
	}


	public UUID actor() {
		return access.actor().getId();
	}


	public void validate(PaymentDtos.RefundInput input) {
		if (input.occurredAt().isAfter(clock.now())) {
			throw new PaymentValidationException("Thời điểm hoàn tiền không được ở tương lai.");
		}
		attachments.require(input.evidenceAttachmentId(), AttachmentPurpose.REFUND_EVIDENCE);
	}
}
