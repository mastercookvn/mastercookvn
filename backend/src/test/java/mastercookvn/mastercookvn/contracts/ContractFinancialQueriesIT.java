package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.payments.PaymentDtos.PaymentFilter;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class ContractFinancialQueriesIT extends ContractWorkflowFixture {
	@Test
	void ownerPredicatesApplyBeforeContractCountsAndPaymentReads() {
		var page = new PageQuery(0, 1, null);
		role("CUSTOMER");
		assertThat(contracts.contracts(null, null, null, page).totalElements()).isEqualTo(1);
		var other = UUID.randomUUID();
		jdbc.update("insert into customers(id,name,phone) values (?,'Người khác','0900567892')", other);
		jdbc.update("update accounts set customer_id = ? where id = ?", other, ACTOR);
		entities.clear();
		assertThat(contracts.contracts(null, null, issued.number(), page).totalElements()).isZero();
		assertThatThrownBy(() -> contracts.contract(issued.id())).isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> payments.transactions(new PaymentFilter(issued.id(), null, null, null, null), page))
				.isInstanceOf(ApplicationException.class);
		role("STOREKEEPER");
		assertThatThrownBy(() -> contracts.contracts(null, null, null, page)).isInstanceOf(AccessDeniedException.class);
	}


	@Test
	void paymentFiltersUseVietnamDatesAndCountAllocationsOnce() {
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("query-one-" + UUID.randomUUID()));
		payments.manual(issued.id(), UUID.randomUUID(), deposit("query-two-" + UUID.randomUUID()));
		var day = LocalDate.of(2027, 1, 2);
		var page = payments.transactions(
				new PaymentFilter(issued.id(), TransactionKind.PAYMENT, PaymentStatus.SUCCEEDED, day, day),
				new PageQuery(0, 1, "amount,desc"));
		assertThat(page.totalElements()).isEqualTo(2);
		assertThat(page.items()).hasSize(1);
		assertThat(page.items().getFirst().allocations()).hasSize(2);
		assertThat(page.hasNext()).isTrue();
		assertThat(payments.transactions(new PaymentFilter(issued.id(), null, null, day.minusDays(1), day.minusDays(1)),
				new PageQuery(0, 20, null)).totalElements()).isZero();
		assertThat(contracts.contracts(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT, issued.orderId(),
				issued.number(), new PageQuery(0, 20, null)).totalElements()).isEqualTo(1);
		assertThat(contracts.contracts(null, null, "%", new PageQuery(0, 20, null)).totalElements()).isZero();
	}
}
