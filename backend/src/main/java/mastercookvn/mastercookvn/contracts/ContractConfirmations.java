package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;

import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.attachments.AttachmentReferences;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import mastercookvn.mastercookvn.booking.BookingAccess;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractConfirmations {
	private final ContractConfirmationWriter writer;

	private final BookingAccess access;

	private final AttachmentReferences attachments;

	private final Validator validator;

	public ContractConfirmations(ContractConfirmationWriter writer, BookingAccess access,
			AttachmentReferences attachments, Validator validator) {
		this.writer = writer;
		this.access = access;
		this.attachments = attachments;
		this.validator = validator;
	}


	public ContractView online(UUID id, OnlineConfirmation request) {
		access.require(CUSTOMER);
		validate(request);
		var contract = writer.lock(id);
		if (!access.customer().getId().equals(contract.getOrder().getCustomer().getId())) {
			throw new org.springframework.security.access.AccessDeniedException("Hợp đồng không thuộc khách hàng.");
		}
		requireCurrent(contract, request.contentVersion());
		return writer.online(contract, access.actor());
	}


	public ContractView paper(UUID id, PaperConfirmation request) {
		access.require(CONSULTANT);
		validate(request);
		var contract = writer.lock(id);
		requireCurrent(contract, request.contentVersion());
		attachments.require(request.signedAttachmentId(), AttachmentPurpose.SIGNED_CONTRACT);
		return writer.paper(contract, access.actor(), request);
	}


	private void requireCurrent(Contract contract, String version) {
		if (!writer.version(contract).equals(version)
				|| (contract.getStatus() != ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT
						&& contract.getStatus() != ContractStatus.ACTIVE)) {
			throw new BookingConflictException("Nội dung hợp đồng đã đổi hoặc hợp đồng đã hết hiệu lực.");
		}
	}


	private void validate(Object input) {
		if (input == null || !validator.validate(input).isEmpty()) {
			throw new BookingConflictException("Thông tin xác nhận hợp đồng không hợp lệ.");
		}
	}
}
