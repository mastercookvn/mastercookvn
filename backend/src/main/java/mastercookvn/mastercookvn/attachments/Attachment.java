package mastercookvn.mastercookvn.attachments;

import java.time.OffsetDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "attachments")
@Getter
@Setter
public class Attachment extends BaseEntity {
	@Enumerated(EnumType.STRING)
	private AttachmentDtos.AttachmentPurpose purpose = AttachmentDtos.AttachmentPurpose.DISH_IMAGE;

	private String storageKey;

	private String originalName;

	private String contentType;

	private long size;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "uploaded_by_id")
	private Account uploadedBy;

	private OffsetDateTime uploadedAt;
}
