package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CancellationConcurrencyIT extends CommittedContractWorkflowFixture {
	@Test
	void twoConfirmationsApplyCancellationOnlyOnce() throws Exception {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("cancellation-race"));
		role("CUSTOMER");
		var preview = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(issued.issuedMeals().getFirst().mealId()), "Hủy"));
		commitFixture();
		var values = race(() -> {
			role("CUSTOMER");
			return contracts.confirmCancellation(preview.id(), UUID.randomUUID()).id();
		}, () -> {
			role("CONSULTANT");
			return contracts.confirmCancellation(preview.id(), UUID.randomUUID()).id();
		});
		assertThat(values).containsOnly(preview.id());
		assertThat(jdbc.queryForObject("select count(*) from meal_cancellations where meal_id = ?", Integer.class,
				issued.issuedMeals().getFirst().mealId())).isEqualTo(1);
		assertThat(jdbc.queryForObject(
				"select count(*) from equipment_reservations where meal_id = ? and status = 'RELEASED'", Integer.class,
				issued.issuedMeals().getFirst().mealId())).isEqualTo(1);
	}
}
