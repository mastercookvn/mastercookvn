package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.application.ApplicationException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"app.sepay.account-number=123456789", "app.sepay.bank=MBBank",
		"app.sepay.webhook-api-key=local-test-only-sepay-key"})
class SettlementConcurrencyIT extends CommittedContractWorkflowFixture {
	private OnlinePaymentView request;

	@Test
	void concurrentClosureKeepsOneOriginalAudit() throws Exception {
		ready();
		UUID meal = issued.issuedMeals().getFirst().mealId();
		var key = UUID.randomUUID();
		commitFixture();
		var results = race(() -> {
			role("ACCOUNTANT");
			return contracts.close(meal, key);
		}, () -> {
			role("ACCOUNTANT");
			return contracts.close(meal, key);
		});
		assertThat(results.getFirst()).isEqualTo(results.getLast());
		assertThat(results.getFirst().closed()).isTrue();
		assertThat(jdbc.queryForObject("select count(*) from settlement_events where meal_id = ? and action = 'CLOSE'",
				Integer.class, meal)).isEqualTo(1);
	}


	@Test
	void receiptAndClosureSerializeWithoutLosingMoney() throws Exception {
		ready();
		UUID meal = issued.issuedMeals().getFirst().mealId();
		commitFixture();
		var results = race(() -> {
			role("ACCOUNTANT");
			try {
				contracts.close(meal, UUID.randomUUID());
				return "CLOSED";
			} catch (ApplicationException expected) {
				return "BALANCE_CHANGED";
			}
		}, () -> {
			payments.notification("Apikey local-test-only-sepay-key",
					new PaymentNotification(812345L, "MBBank", "2027-01-02 01:00:00", "123456789",
							request.providerReference(), request.providerReference(), "in", new BigDecimal("10000"),
							"SETTLEMENT-RACE-LATE", BigDecimal.ZERO, null, null));
			return "RECEIVED";
		});
		assertThat(results).contains("RECEIVED");
		role("ACCOUNTANT");
		var finalView = contracts.settlement(meal);
		assertThat(finalView.payments()).isEqualByComparingTo("110000");
		assertThat(finalView.balance()).isEqualByComparingTo("-10000");
		assertThat(finalView.closed()).isFalse();
	}


	private void ready() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("SETTLEMENT-RACE-DEPOSIT"));
		role("CUSTOMER");
		request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("10000"), issued.issuedMeals().getFirst().mealId(), null));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("SETTLEMENT-RACE-BALANCE"));
		jdbc.update("update meals set status = 'AWAITING_SETTLEMENT' where id = ?",
				issued.issuedMeals().getFirst().mealId());
		entities.clear();
	}
}
