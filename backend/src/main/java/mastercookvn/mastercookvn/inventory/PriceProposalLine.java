package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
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
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.PriceDecision;

@Entity
@Table(name = "price_proposal_lines")
@Getter
@Setter
public class PriceProposalLine extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "batch_id")
	private PriceProposalBatch batch;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingredient_id")
	private Ingredient ingredient;

	@Column(precision = 24, scale = 0)
	private BigDecimal previousPrice;

	@Column(precision = 24, scale = 0)
	private BigDecimal proposedPrice;

	@Column(precision = 24, scale = 0)
	private BigDecimal selectedPrice;

	@Enumerated(EnumType.STRING)
	private PriceDecision status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "processed_by_id")
	private Account processedBy;

	private OffsetDateTime processedAt;

	private UUID decisionIdempotencyKey;
}
