package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.ConfirmationMethod;
import mastercookvn.mastercookvn.api.ApiTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractBalances {
	private final JdbcTemplate jdbc;

	private final ContractContent content;

	public ContractBalances(JdbcTemplate jdbc, ContractContent content) {
		this.jdbc = jdbc;
		this.content = content;
	}


	public ContractView view(Contract contract) {
		var original = content.decode(contract.getContentSnapshot());
		var issued = content.payload(contract.getContentSnapshot());
		var paid = amount(contract.getId(), "PAYMENT");
		var refunded = amount(contract.getId(), "REFUND");
		var confirmation = jdbc.query("""
				select * from document_confirmations where contract_id = ?
				""", (row, index) -> new ConfirmationView(row.getObject("id", UUID.class),
				ConfirmationMethod.valueOf(row.getString("method")), row.getObject("confirmed_by_id", UUID.class),
				row.getString("signer_name"), row.getObject("signed_at", java.time.OffsetDateTime.class),
				row.getObject("recorded_by_id", UUID.class), row.getObject("signed_attachment_id", UUID.class)),
				contract.getId()).stream().findFirst().orElse(null);
		return original.toBuilder().status(ContractStatus.valueOf(contract.getStatus().name()))
				.currentTotalValue(contract.getTotalValue()).requiredDeposit(contract.getRequiredDeposit())
				.confirmation(confirmation).paid(paid).refunded(refunded)
				.balance(contract.getTotalValue().subtract(paid).add(refunded))
				.customerAddress(issued.customerAddress()).policySnapshot(issued.settings().values()).build();
	}


	public String version(Contract contract) {
		return content.decode(contract.getContentSnapshot()).contentVersion();
	}


	private BigDecimal amount(UUID id, String type) {
		return jdbc.queryForObject("""
				select coalesce(sum(amount),0) from payment_transactions
				where contract_id = ? and status = 'SUCCEEDED' and type = ?
				""", BigDecimal.class, id, type);
	}
}
