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

class SettlementServiceIT extends ContractWorkflowFixture {
	@Test
	void cancelledUsesRetainedNotServiceValue() {
		activate();
		role("CUSTOMER");
		var request = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(first()), "Hủy một bữa"));
		contracts.confirmCancellation(request.id(), UUID.randomUUID());
		var value = contracts.settlement(first());
		assertThat(value.currentValue()).isEqualByComparingTo("100000");
		assertThat(value.postCancellationObligation()).isEqualByComparingTo("50000");
		assertThat(value.totalPayable()).isEqualByComparingTo("50000");
		assertThat(value.balance()).isZero();
	}


	@Test
	void cannotCloseWithBalanceOrUncountedIssue() {
		activate();
		role("ACCOUNTANT");
		assertThatThrownBy(() -> contracts.close(first(), UUID.randomUUID())).isInstanceOf(ApplicationException.class);
		assertThat(contracts.settlement(first()).balance()).isEqualByComparingTo("50000");
	}


	@Test
	void cancelledZeroBalanceAutoClosesButRemainsCancelled() {
		role("CUSTOMER");
		contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(issued.issuedMeals().stream().map(ContractMealSnapshot::mealId).toList(), "Hủy"));
		var value = contracts.settlement(first());
		assertThat(value.closed()).isTrue();
		assertThat(value.balance()).isZero();
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, first()))
				.isEqualTo("CANCELLED");
		assertThat(contracts.contract(issued.id()).status().name()).isEqualTo("CANCELLED");
	}


	@Test
	void lateFundsReopenClosedSettlement() {
		role("CUSTOMER");
		contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(issued.issuedMeals().stream().map(ContractMealSnapshot::mealId).toList(), "Hủy"));
		assertThat(contracts.settlement(first()).closed()).isTrue();
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("10000"), ManualPaymentMethod.CASH, NOW, "LATE-SETTLEMENT", null,
						List.of(new AllocationInput(first(), new BigDecimal("10000")))));
		var value = contracts.settlement(first());
		assertThat(value.closed()).isFalse();
		assertThat(value.balance()).isEqualByComparingTo("-10000");
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, first()))
				.isEqualTo("CANCELLED");
		assertThat(jdbc.queryForObject("select count(*) from settlement_events where meal_id = ? and action = 'REOPEN'",
				Integer.class, first())).isEqualTo(1);
	}


	@Test
	void contractClosesOnlyWhenEveryMealTerminalAndBalanced() {
		activate();
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("SETTLEMENT-BALANCE"));
		jdbc.update("update meals set status = 'AWAITING_SETTLEMENT' where order_id = ?", issued.orderId());
		entities.clear();
		contracts.close(first(), UUID.randomUUID());
		assertThat(contracts.contract(issued.id()).status().name()).isEqualTo("ACTIVE");
		contracts.close(issued.issuedMeals().get(1).mealId(), UUID.randomUUID());
		assertThat(contracts.contract(issued.id()).status().name()).isEqualTo("COMPLETED");
	}


	@Test
	void replayDoesNotOverwriteOriginalCloseAudit() {
		activate();
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("SETTLEMENT-REPLAY"));
		jdbc.update("update meals set status = 'AWAITING_SETTLEMENT' where id = ?", first());
		entities.clear();
		var key = UUID.randomUUID();
		var value = contracts.close(first(), key);
		assertThat(contracts.close(first(), key)).isEqualTo(value);
		assertThat(value.closedById()).isEqualTo(ACTOR);
		assertThat(jdbc.queryForObject("select count(*) from settlement_events where meal_id = ? and action = 'CLOSE'",
				Integer.class, first())).isEqualTo(1);
	}


	@Test
	void ownerScopeAndAccountantClosureAreSeparatePermissions() {
		role("CUSTOMER");
		assertThatThrownBy(() -> contracts.close(first(), UUID.randomUUID()))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
		var stranger = UUID.randomUUID();
		jdbc.update("insert into customers(id,name,phone) values (?,'Khách khác','0900567894')", stranger);
		jdbc.update("update accounts set customer_id = ? where id = ?", stranger, ACTOR);
		entities.clear();
		assertThatThrownBy(() -> contracts.settlement(first())).isInstanceOf(ApplicationException.class);
	}


	@Test
	void expiredUnservedContractDoesNotChargeItsServicePrice() {
		expireAtBoundary();
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("10000"), ManualPaymentMethod.CASH, NOW, "EXPIRED-SETTLEMENT",
						null, List.of(new AllocationInput(first(), new BigDecimal("10000")))));
		var value = contracts.settlement(first());
		assertThat(value.currentValue()).isEqualByComparingTo("100000");
		assertThat(value.totalPayable()).isZero();
		assertThat(value.balance()).isEqualByComparingTo("-10000");
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, first()))
				.isEqualTo("PLANNED");
	}


	private UUID first() {
		return issued.issuedMeals().getFirst().mealId();
	}


	private void activate() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("SETTLEMENT-DEPOSIT"));
	}
}
