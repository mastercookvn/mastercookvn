package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

@Service
@Profile("api-review")
public class ReviewAttachmentOperations implements AttachmentOperations {
	@Override
	public AttachmentView upload(UUID key, AttachmentPurpose purpose, Upload upload) {
		throw new NotImplementedException();
	}


	@Override
	public AttachmentView attachment(UUID id) {
		throw new NotImplementedException();
	}
}
