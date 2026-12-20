package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.ContractStatus;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import org.junit.jupiter.api.Test;

class ManualPaymentIT extends ContractWorkflowFixture {
	@Test
	void allocationsMustEqualAmountAndBelongToContract() {
		role("ACCOUNTANT");
		var input = new ManualPaymentInput(new BigDecimal("100000"), ManualPaymentMethod.CASH, NOW, "invalid", null,
				List.of(new AllocationInput(issued.issuedMeals().getFirst().mealId(), BigDecimal.ONE)));
		assertThatThrownBy(() -> payments.manual(issued.id(), UUID.randomUUID(), input))
				.isInstanceOf(ApplicationException.class);
		var foreign = new ManualPaymentInput(new BigDecimal("100000"), ManualPaymentMethod.CASH, NOW, "foreign", null,
				List.of(new AllocationInput(UUID.randomUUID(), new BigDecimal("100000"))));
		assertThatThrownBy(() -> payments.manual(issued.id(), UUID.randomUUID(), foreign))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
	}


	@Test
	void duplicateKeyDoesNotDoubleCollect() {
		role("ACCOUNTANT");
		var key = UUID.randomUUID();
		var input = deposit("receipt-" + UUID.randomUUID());
		var first = payments.manual(issued.id(), key, input);
		assertThat(payments.manual(issued.id(), key, input)).isEqualTo(first);
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where contract_id = ?",
				BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
	}


	@Test
	void classifiesDepositAndExcessOnce() {
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("initial-" + UUID.randomUUID()));
		var second = payments.manual(issued.id(), UUID.randomUUID(), deposit("extra-" + UUID.randomUUID()));
		assertThat(second.allocations()).allSatisfy(allocation -> {
			assertThat(allocation.requiredDepositPortion()).isZero();
			assertThat(allocation.prepaymentPortion()).isEqualByComparingTo("50000");
		});
		assertThat(contracts.contract(issued.id()).paid()).isEqualByComparingTo("200000");
	}


	@Test
	void lateManualFundsCreateRefundDueWithoutReactivation() {
		expireAtBoundary();
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("late-" + UUID.randomUUID()));
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.EXPIRED);
		assertThat(jdbc.queryForObject("""
				select sum(r.amount) from payment_refund_obligations r
				join payment_allocations a on a.id = r.allocation_id
				join payment_transactions t on t.id = a.transaction_id where t.contract_id = ?
				""", BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
		assertThat(jdbc.queryForObject("select count(*) from meals where order_id = ? and status = 'CONFIRMED'",
				Integer.class, issued.orderId())).isZero();
	}


	@Test
	void changedReplayAndDuplicateReferenceCannotCollectAgain() {
		role("ACCOUNTANT");
		var key = UUID.randomUUID();
		var original = deposit("unique-" + UUID.randomUUID());
		payments.manual(issued.id(), key, original);
		assertThatThrownBy(() -> payments.manual(issued.id(), key, deposit("changed-" + UUID.randomUUID())))
				.isInstanceOf(PaymentConflictException.class);
		assertThatThrownBy(() -> payments.manual(issued.id(), UUID.randomUUID(), original))
				.isInstanceOf(PaymentConflictException.class);
		assertThat(contracts.contract(issued.id()).paid()).isEqualByComparingTo("100000");
	}


	@Test
	void totalDepositCannotReplaceMissingMealAllocation() {
		role("CUSTOMER");
		contracts.confirm(issued.id(),
				new mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		var input = new ManualPaymentInput(new BigDecimal("100000"), ManualPaymentMethod.CASH, NOW,
				"one-meal-" + UUID.randomUUID(), null,
				List.of(new AllocationInput(issued.issuedMeals().getFirst().mealId(), new BigDecimal("100000"))));
		payments.manual(issued.id(), UUID.randomUUID(), input);
		assertThat(contracts.contract(issued.id()).status())
				.isEqualTo(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT);
	}


	@Test
	void expiryAlsoCreatesRefundDueForEarlierReceipts() {
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("before-expiry-" + UUID.randomUUID()));
		expireAtBoundary();
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.EXPIRED);
		assertThat(jdbc.queryForObject("""
				select sum(r.amount) from payment_refund_obligations r
				join payment_allocations a on a.id = r.allocation_id
				join payment_transactions t on t.id = a.transaction_id where t.contract_id = ?
				""", BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
	}


	@Test
	void databaseRejectsUnbalancedSuccessfulTransactions() {
		role("ACCOUNTANT");
		var payment = payments.manual(issued.id(), UUID.randomUUID(), deposit("constraints-" + UUID.randomUUID()));
		jdbc.update("update payment_allocations set amount = amount + 1 where transaction_id = ?", payment.id());
		assertThatThrownBy(() -> jdbc.execute("set constraints all immediate"))
				.isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
	}


	@Test
	void movingAllocationCannotUnbalanceItsOriginalTransaction() {
		role("ACCOUNTANT");
		var payment = payments.manual(issued.id(), UUID.randomUUID(), deposit("move-" + UUID.randomUUID()));
		jdbc.execute("set constraints all immediate");
		jdbc.execute("set constraints all deferred");
		var failed = UUID.randomUUID();
		jdbc.update("""
				insert into payment_transactions(id,contract_id,type,method,amount,status,occurred_at)
				values (?,?,'PAYMENT','CASH',100000,'FAILED',?)
				""", failed, issued.id(), NOW);
		jdbc.update("update payment_allocations set transaction_id = ? where transaction_id = ?", failed, payment.id());
		assertThatThrownBy(() -> jdbc.execute("set constraints all immediate"))
				.isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
	}
}
