package mastercookvn.mastercookvn.inventory;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "price_proposal_batches")
@Getter
@Setter
public class PriceProposalBatch extends BaseEntity {
	private YearMonth month;

	private OffsetDateTime calculationAt;

	private OffsetDateTime fromDate;

	private OffsetDateTime toDate;

	private OffsetDateTime createdAt;

	@Enumerated(EnumType.STRING)
	private PriceProposalSource source;

	@Enumerated(EnumType.STRING)
	private PriceProposalBatchStatus status;
}
