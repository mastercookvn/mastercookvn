package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

@Service
public class AttachmentService {
	public AttachmentView upload(UUID idempotencyKey, AttachmentPurpose purpose, Upload upload) {
		throw new NotImplementedException();
	}


	public AttachmentView attachment(UUID attachmentId) {
		throw new NotImplementedException();
	}
}
