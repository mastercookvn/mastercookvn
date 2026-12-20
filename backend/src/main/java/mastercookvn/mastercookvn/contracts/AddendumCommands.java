package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.UUID;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.api.ApiTypes.AddendumStatus;
import mastercookvn.mastercookvn.attachments.AttachmentReferences;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumCommands {
	private final AddendumContext context;

	private final AddendumStore store;

	private final AddendumConfirmationRecords confirmations;

	private final Validator validator;

	public AddendumCommands(AddendumContext context, AddendumStore store, AddendumConfirmationRecords confirmations,
			Validator validator) {
		this.context = context;
		this.store = store;
		this.confirmations = confirmations;
		this.validator = validator;
	}


	public AddendumView online(UUID id, OnlineConfirmation input) {
		var value = store.read(id);
		var contract = context.readable(value.contractId());
		context.customer(contract);
		validate(id, input, input == null ? null : input.contentVersion());
		confirmations.online(id, context.actor());
		confirmations.apply(value.contractId());
		return store.read(id);
	}


	public AddendumView paper(UUID id, PaperConfirmation input) {
		context.consultant();
		var value = store.read(id);
		context.readable(value.contractId());
		validate(id, input, input == null ? null : input.contentVersion());
		confirmations.paper(id, context.actor(), input);
		confirmations.apply(value.contractId());
		return store.read(id);
	}


	public AddendumView cancel(UUID id) {
		context.consultant();
		var value = store.read(id);
		context.readable(value.contractId());
		value = store.read(id);
		if (value.status() == AddendumStatus.APPLIED) {
			throw new BookingConflictException("Không được hủy phụ lục đã áp dụng.");
		}
		confirmations.cancel(id, context.actor());
		return store.read(id);
	}


	private void validate(UUID id, Object input, String version) {
		var current = store.read(id);
		if (input == null || !validator.validate(input).isEmpty() || !current.contentVersion().equals(version)
				|| current.status() == AddendumStatus.CANCELLED) {
			throw new BookingConflictException("Nội dung xác nhận không khớp phụ lục hiện tại.");
		}
	}
}
