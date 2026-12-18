package mastercookvn.mastercookvn.attachments;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AttachmentNotFoundException extends ApplicationException {
	public AttachmentNotFoundException() {
		super(Kind.NOT_FOUND, "ATTACHMENT_NOT_FOUND", "Không tìm thấy tệp đã tải lên hoàn tất.");
	}
}
