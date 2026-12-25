package mastercookvn.mastercookvn.attachments;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AttachmentConflictException extends ApplicationException {
	public AttachmentConflictException() {
		super(Kind.CONFLICT, "ATTACHMENT_REPLAY_CONFLICT",
				"Tệp này đã được tải lên với nội dung khác. Vui lòng tải lại trang và thử lại.");
	}
}
