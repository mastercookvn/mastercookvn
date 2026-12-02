package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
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
import mastercookvn.mastercookvn.attachments.Attachment;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.PaymentMethod;
import mastercookvn.mastercookvn.persistence.DomainTypes.PaymentStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.PaymentTransactionKind;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
public class PaymentTransaction extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "contract_id")
	private Contract contract;

	@Enumerated(EnumType.STRING)
	private PaymentTransactionKind type;

	@Enumerated(EnumType.STRING)
	private PaymentMethod method;

	@Column(precision = 24, scale = 0)
	private BigDecimal amount;

	@Enumerated(EnumType.STRING)
	private PaymentStatus status;

	private String referenceCode;

	private OffsetDateTime occurredAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "recorded_by_id")
	private Account recordedBy;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "evidence_attachment_id")
	private Attachment evidenceAttachment;
}
