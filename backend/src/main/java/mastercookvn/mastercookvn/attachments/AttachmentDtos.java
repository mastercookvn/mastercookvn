package mastercookvn.mastercookvn.attachments;

import java.time.OffsetDateTime;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.core.io.InputStreamSource;

public final class AttachmentDtos {
	private AttachmentDtos() {
	}

	public enum AttachmentPurpose {
		DISH_IMAGE, SIGNED_CONTRACT, SIGNED_ADDENDUM, PAYMENT_EVIDENCE, REFUND_EVIDENCE
	}

	public record AttachmentView(UUID id, String storageKey, String originalName, String contentType, long size,
			UUID uploadedById, OffsetDateTime uploadedAt,
			@Schema(description = "Derived from the storage key and configuration. The bucket is public: anyone with the URL can read the file.") String url) {
	}

	public record Upload(String originalName, String contentType, long size, InputStreamSource content) {
	}
}
