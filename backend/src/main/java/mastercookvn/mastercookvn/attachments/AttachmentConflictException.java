package mastercookvn.mastercookvn.attachments;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class AttachmentConflictException extends ApplicationException {
	public AttachmentConflictException() {
		super(Kind.CONFLICT, "ATTACHMENT_REPLAY_CONFLICT",
				"Nội dung hoặc mục đích không khớp với khóa tải lên đã dùng.");
	}
}
