package mastercookvn.mastercookvn.equipment;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "count_lines")
@Getter
@Setter
public class CountLine extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "count_report_id")
	private CountReport countReport;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "issue_line_id", unique = true)
	private EquipmentIssueLine issueLine;

	private int returnedGood;

	private int damaged;

	private int lost;

	private int customerLiableQuantity;

	@Column(precision = 24, scale = 0)
	private BigDecimal compensationUnitPriceSnapshot;

	private String reason;
}
