package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import mastercookvn.mastercookvn.contracts.ContractDtos.ContractMealSnapshot;

/**
 * The issued contract as stored in {@code contracts.content_snapshot}: parties, meals with their prices and
 * equipment compensation prices, terms and deposit. It never changes after issuance.
 */
public record ContractContent(String customerName, String customerPhone, String terms,
		List<ContractMealSnapshot> meals, BigDecimal totalValue, BigDecimal minimumDepositRate,
		BigDecimal requiredDeposit, OffsetDateTime quotationValidUntil) {
	public ContractContent {
		meals = List.copyOf(meals);
	}
}
