package mastercookvn.mastercookvn.contracts;

import java.time.OffsetDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.attachments.Attachment;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.ConfirmationMethod;

@Entity
@Table(name = "document_confirmations")
@Getter
@Setter
public class DocumentConfirmation extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "contract_id", unique = true)
	private Contract contract;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "addendum_id", unique = true)
	private Addendum addendum;

	@Enumerated(EnumType.STRING)
	private ConfirmationMethod method;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "confirmed_by_id")
	private Account confirmedBy;

	private String signerName;

	private OffsetDateTime signedAt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recorded_by_id")
	private Account recordedBy;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "signed_attachment_id")
	private Attachment signedAttachment;
}
