package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

@Service
@Lazy
@Profile("!api-review")
public class AttachmentService implements AttachmentOperations {
	private final AttachmentUploadRecords records;

	private final AttachmentUploadContext context;

	private final ObjectStorage storage;

	private final AttachmentUrls urls;

	public AttachmentService(@Lazy AttachmentUploadRecords records, @Lazy AttachmentUploadContext context,
			@Lazy ObjectStorage storage, AttachmentUrls urls) {
		this.records = records;
		this.context = context;
		this.storage = storage;
		this.urls = urls;
	}


	@Override
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public AttachmentView upload(UUID idempotencyKey, AttachmentPurpose purpose, Upload upload) {
		context.requirePurpose(purpose);
		if (idempotencyKey == null) {
			throw new IllegalArgumentException("Thiếu khóa tải lên.");
		}
		var content = ValidatedUpload.read(purpose, upload);
		var intent = records.begin(context.request(idempotencyKey, purpose, content));
		if (intent.attachmentId() != null) {
			return records.view(intent.attachmentId(), urls);
		}
		storage.put(intent.storageKey(), content.upload());
		UUID completed = records.complete(intent);
		return records.view(completed, urls);
	}


	@Override
	public AttachmentView attachment(UUID attachmentId) {
		var view = records.view(attachmentId, urls);
		if (!context.actor().equals(view.uploadedById()) && !ApiRoles
				.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{Role.BRANCH_MANAGER})) {
			throw new AccessDeniedException("Bạn không có quyền xem thông tin tệp này.");
		}
		return view;
	}
}
