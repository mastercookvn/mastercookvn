package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import java.util.Map;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class AttachmentUploadContext {
	private static final Map<AttachmentPurpose, Role> PURPOSE_ROLES = Map.of(AttachmentPurpose.DISH_IMAGE,
			Role.BRANCH_MANAGER, AttachmentPurpose.SIGNED_CONTRACT, Role.CONSULTANT, AttachmentPurpose.SIGNED_ADDENDUM,
			Role.CONSULTANT, AttachmentPurpose.PAYMENT_EVIDENCE, Role.ACCOUNTANT, AttachmentPurpose.REFUND_EVIDENCE,
			Role.ACCOUNTANT);

	private final CurrentAccount currentAccount;

	private final BusinessClock clock;

	public AttachmentUploadContext(@Lazy CurrentAccount currentAccount, BusinessClock clock) {
		this.currentAccount = currentAccount;
		this.clock = clock;
	}


	UUID actor() {
		return currentAccount.requireAccountId();
	}


	void requirePurpose(AttachmentPurpose purpose) {
		if (purpose == null) {
			throw new IllegalArgumentException("Thiếu mục đích tải lên.");
		}
		Role role = PURPOSE_ROLES.get(purpose);
		if (!ApiRoles.allows(SecurityContextHolder.getContext().getAuthentication(), new Role[]{role})) {
			throw new AccessDeniedException("Bạn không có quyền tải lên loại tệp này.");
		}
	}


	AttachmentUploadRecords.Request request(UUID key, AttachmentPurpose purpose, ValidatedUpload upload) {
		return new AttachmentUploadRecords.Request(actor(), key, purpose, upload, clock.now());
	}
}
