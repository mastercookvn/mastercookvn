package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static mastercookvn.mastercookvn.api.ApiTypes.*;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class PaymentReadModels {
	private final JdbcTemplate jdbc;

	public PaymentReadModels(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public PaymentView view(UUID id) {
		var allocations = jdbc.query("""
				select * from payment_allocations where transaction_id = ? order by meal_id
				""",
				(row, index) -> new AllocationView(row.getObject("meal_id", UUID.class), row.getBigDecimal("amount"),
						row.getBigDecimal("required_deposit_portion"), row.getBigDecimal("prepayment_portion")),
				id);
		return jdbc.queryForObject("select * from payment_transactions where id = ?",
				(row, index) -> new PaymentView(id, row.getObject("contract_id", UUID.class),
						TransactionKind.valueOf(row.getString("type")), PaymentMethod.valueOf(row.getString("method")),
						row.getBigDecimal("amount"), PaymentStatus.valueOf(row.getString("status")),
						row.getString("reference_code"), row.getObject("occurred_at", OffsetDateTime.class),
						row.getObject("recorded_by_id", UUID.class),
						row.getObject("evidence_attachment_id", UUID.class), allocations),
				id);
	}
}
