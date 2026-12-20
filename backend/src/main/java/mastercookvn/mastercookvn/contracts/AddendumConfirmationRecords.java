package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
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
public class AddendumConfirmationRecords {
	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	private final AttachmentReferences attachments;

	private final AddendumApplication application;

	public AddendumConfirmationRecords(JdbcTemplate jdbc, BusinessClock clock, AttachmentReferences attachments,
			AddendumApplication application) {
		this.jdbc = jdbc;
		this.clock = clock;
		this.attachments = attachments;
		this.application = application;
	}


	public void online(UUID id, UUID actor) {
		application.requireCapacity(id);
		jdbc.update(
				"""
						insert into document_confirmations(id,addendum_id,method,confirmed_by_id,signer_name,signed_at,recorded_by_id,content_version)
						select ?,a.id,'ONLINE',?,'Xác nhận trực tuyến',?,?,v.content_version
						from addenda a join addendum_versions v on v.addendum_id = a.id where a.id = ?
						on conflict(addendum_id) do nothing
						""",
				UUID.randomUUID(), actor, clock.now(), actor, id);
	}


	public void paper(UUID id, UUID actor, ContractDtos.PaperConfirmation input) {
		application.requireCapacity(id);
		attachments.require(input.signedAttachmentId(), AttachmentPurpose.SIGNED_ADDENDUM);
		if (input.signedAt().isAfter(clock.now())) {
			throw new BookingConflictException("Thời điểm ký không được ở tương lai.");
		}
		jdbc.update(
				"""
						insert into document_confirmations(id,addendum_id,method,signer_name,signed_at,recorded_by_id,signed_attachment_id,content_version)
						select ?,a.id,'PAPER',?,?,?,?,v.content_version from addenda a
						join addendum_versions v on v.addendum_id = a.id where a.id = ?
						on conflict(addendum_id) do nothing
						""",
				UUID.randomUUID(), input.signerName().strip(), input.signedAt(), actor, input.signedAttachmentId(), id);
	}


	public void apply(UUID contract) {
		application.applyFunded(contract);
	}


	public void cancel(UUID id, UUID actor) {
		jdbc.update("update addenda set status = 'CANCELLED' where id = ? and status <> 'CANCELLED'", id);
		jdbc.update("""
				update addendum_versions set cancelled_at = coalesce(cancelled_at,?),
				cancelled_by_id = coalesce(cancelled_by_id,?) where addendum_id = ?
				""", clock.now(), actor, id);
	}
}
