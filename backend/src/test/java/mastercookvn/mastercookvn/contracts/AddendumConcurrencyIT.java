package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.payments.PaymentDtos.AllocationInput;
import mastercookvn.mastercookvn.payments.PaymentDtos.ManualPaymentInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AddendumConcurrencyIT extends CommittedContractWorkflowFixture {
	private UUID meal;

	@Override
	protected int servingTables() {
		return 20;
	}


	@Override
	protected BigDecimal dishPrice() {
		return new BigDecimal("1000000");
	}


	@BeforeEach
	void activateOriginal() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), new ManualPaymentInput(new BigDecimal("20000000"),
				ManualPaymentMethod.CASH, NOW, "activation-" + UUID.randomUUID(), null, issued.issuedMeals().stream()
						.map(value -> new AllocationInput(value.mealId(), new BigDecimal("10000000"))).toList()));
		meal = issued.issuedMeals().getFirst().mealId();
		role("CONSULTANT");
	}


	@Test
	void simultaneousConfirmationAndDepositApplyOneWorkingChange() throws Exception {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(),
				new AddendumInput(24, List.of(), "Thêm bốn bàn"));
		String original = jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class,
				issued.id());
		commitFixture();
		race(() -> {
			role("CUSTOMER");
			return contracts.confirmAddendum(addendum.id(), new OnlineConfirmation(true, addendum.contentVersion()))
					.id();
		}, () -> {
			extra();
			return addendum.id();
		});
		assertAppliedOnce(addendum.id(), original);
	}


	@Test
	void duplicateConcurrentConfirmationsCannotDoubleApplyFundedAddendum() throws Exception {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(),
				new AddendumInput(24, List.of(), "Thêm bốn bàn"));
		extra();
		String original = jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class,
				issued.id());
		commitFixture();
		Callable<UUID> confirm = () -> {
			role("CUSTOMER");
			return contracts.confirmAddendum(addendum.id(), new OnlineConfirmation(true, addendum.contentVersion()))
					.id();
		};
		var ids = race(confirm, confirm);
		assertThat(ids.getFirst()).isEqualTo(ids.getLast());
		assertAppliedOnce(addendum.id(), original);
	}


	@Test
	void simultaneousReplayCreatesOneOpenAddendum() throws Exception {
		var key = UUID.randomUUID();
		commitFixture();
		Callable<UUID> create = () -> {
			role("CONSULTANT");
			return contracts.createAddendum(meal, key, new AddendumInput(21, List.of(), "Thêm một bàn")).id();
		};
		var ids = race(create, create);
		assertThat(ids.getFirst()).isEqualTo(ids.getLast());
		assertThat(
				jdbc.queryForObject("select count(*) from addenda where contract_id = ?", Integer.class, issued.id()))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(20);
	}


	private void extra() {
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("2000000"), ManualPaymentMethod.CASH, NOW,
						"addendum-" + UUID.randomUUID(), null,
						List.of(new AllocationInput(meal, new BigDecimal("2000000")))));
	}


	private void assertAppliedOnce(UUID addendum, String original) {
		assertThat(jdbc.queryForObject("select status from addenda where id = ?", String.class, addendum))
				.isEqualTo("APPLIED");
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(24);
		assertThat(jdbc.queryForObject("select total_value from contracts where id = ?", BigDecimal.class, issued.id()))
				.isEqualByComparingTo("44000000");
		assertThat(jdbc.queryForObject("select required_deposit from contracts where id = ?", BigDecimal.class,
				issued.id())).isEqualByComparingTo("22000000");
		assertThat(
				jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class, issued.id()))
				.isEqualTo(original);
		assertThat(jdbc.queryForObject("select count(*) from document_confirmations where addendum_id = ?",
				Integer.class, addendum)).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select sum(r.quantity) from equipment_reservations r join meals m on m.id = r.meal_id
				where m.order_id = ? and r.status = 'CONFIRMED'
				""", Integer.class, issued.orderId())).isEqualTo(2);
	}
}
