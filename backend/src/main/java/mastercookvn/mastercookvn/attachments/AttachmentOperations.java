package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

public interface AttachmentOperations {
	AttachmentView upload(UUID idempotencyKey, AttachmentPurpose purpose, Upload upload);


	AttachmentView attachment(UUID attachmentId);
}
