package mastercookvn.mastercookvn.inventory;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import jakarta.persistence.Entity;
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

	private String source;

	private String status;
}
