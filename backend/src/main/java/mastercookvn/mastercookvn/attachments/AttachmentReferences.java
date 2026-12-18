package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AttachmentReferences {
	private final AttachmentRepository attachments;

	public AttachmentReferences(AttachmentRepository attachments) {
		this.attachments = attachments;
	}


	public Attachment require(UUID id, AttachmentPurpose purpose) {
		Attachment attachment = attachments.findById(id).orElseThrow(AttachmentNotFoundException::new);
		if (attachment.getPurpose() != purpose) {
			throw new IllegalArgumentException("Tệp không đúng mục đích sử dụng.");
		}
		return attachment;
	}
}
