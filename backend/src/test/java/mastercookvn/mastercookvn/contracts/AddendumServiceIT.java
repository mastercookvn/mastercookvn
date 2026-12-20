package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.AddendumStatus;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.payments.PaymentDtos.AllocationInput;
import mastercookvn.mastercookvn.payments.PaymentDtos.ManualPaymentInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"app.sepay.account-number=123456789", "app.sepay.bank=MBBank",
		"app.sepay.webhook-api-key=local-test-only-sepay-key"})
class AddendumServiceIT extends ContractWorkflowFixture {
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
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("20000000"), ManualPaymentMethod.CASH, NOW, "original-deposit",
						null, issued.issuedMeals().stream()
								.map(item -> new AllocationInput(item.mealId(), new BigDecimal("10000000"))).toList()));
		entities.clear();
		meal = issued.issuedMeals().getFirst().mealId();
		role("CONSULTANT");
	}


	@Test
	void dishReplacementAtFiveDaysAllowedButLaterRejected() {
		var original = issued.issuedMeals().getFirst().dishes().getFirst().dishId();
		var replacement = replacement();
		var request = new AddendumInput(null,
				List.of(new DishReplacement(original, replacement.getId(), new BigDecimal("1200000"))), "Đổi món");
		moveStart(5);
		assertThat(contracts.previewAddendum(meal, request).after().dishes().getFirst().dishId())
				.isEqualTo(replacement.getId());
		jdbc.update("update meals set starts_at = starts_at - interval '1 second' where id = ?", meal);
		entities.clear();
		assertThatThrownBy(() -> contracts.previewAddendum(meal, request)).isInstanceOf(ApplicationException.class);
	}


	@Test
	void tableChangeAtThreeDaysAllowedButLaterRejected() {
		moveStart(3);
		assertThat(contracts.previewAddendum(meal, change(21)).after().servingTables()).isEqualTo(21);
		jdbc.update("update meals set starts_at = starts_at - interval '1 second' where id = ?", meal);
		entities.clear();
		assertThatThrownBy(() -> contracts.previewAddendum(meal, change(21))).isInstanceOf(ApplicationException.class);
	}


	@Test
	void cumulativeReductionUsesOriginalSignedTables() {
		var first = contracts.createAddendum(meal, UUID.randomUUID(), change(18));
		assertThat(confirm(first).status()).isEqualTo(AddendumStatus.APPLIED);
		role("CONSULTANT");
		var second = contracts.createAddendum(meal, UUID.randomUUID(), change(17));
		assertThat(confirm(second).status()).isEqualTo(AddendumStatus.APPLIED);
		role("CONSULTANT");
		assertThatThrownBy(() -> contracts.previewAddendum(meal, change(16))).isInstanceOf(ApplicationException.class);
	}


	@Test
	void fourTableIncreaseNeedsHalfOfIncreaseDeposit() {
		assertThat(contracts.previewAddendum(meal, change(23)).extraDeposit()).isZero();
		var four = contracts.previewAddendum(meal, change(24));
		assertThat(four.difference()).isEqualByComparingTo("4000000");
		assertThat(four.extraDeposit()).isEqualByComparingTo("2000000");
	}


	@Test
	void onlyOneOpenAddendumPerMeal() {
		var key = UUID.randomUUID();
		var first = contracts.createAddendum(meal, key, change(21));
		assertThat(contracts.createAddendum(meal, key, change(21)).id()).isEqualTo(first.id());
		assertThatThrownBy(() -> contracts.createAddendum(meal, UUID.randomUUID(), change(22)))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> contracts.createAddendum(meal, key, change(22)))
				.isInstanceOf(ApplicationException.class);
		contracts.cancelAddendum(first.id());
		assertThat(contracts.createAddendum(meal, UUID.randomUUID(), change(22)).id()).isNotEqualTo(first.id());
	}


	@Test
	void confirmationWithoutExtraDepositDoesNotApply() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(24));
		assertThat(confirm(addendum).status()).isEqualTo(AddendumStatus.AWAITING_EXTRA_DEPOSIT);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(20);
	}


	@Test
	void paymentThenConfirmationAndReverseApplyOnce() {
		var first = contracts.createAddendum(meal, UUID.randomUUID(), change(24));
		extra("extra-before");
		assertThat(confirm(first).status()).isEqualTo(AddendumStatus.APPLIED);
		assertThat(confirm(first).status()).isEqualTo(AddendumStatus.APPLIED);
		role("CONSULTANT");
		var second = contracts.createAddendum(meal, UUID.randomUUID(), change(28));
		assertThat(confirm(second).status()).isEqualTo(AddendumStatus.AWAITING_EXTRA_DEPOSIT);
		extra("extra-after");
		role("CONSULTANT");
		assertThat(contracts.addendum(second.id()).status()).isEqualTo(AddendumStatus.APPLIED);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(28);
		assertThat(contracts.contract(issued.id()).currentTotalValue()).isEqualByComparingTo("48000000");
	}


	@Test
	void capacityLostBeforeApplyRollsBack() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(21));
		jdbc.update("update equipment_types set owned = 0, ready = 0 where name = 'Activation gear'");
		assertThatThrownBy(() -> confirm(addendum)).isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(20);
		assertThat(jdbc.queryForObject("select count(*) from document_confirmations where addendum_id = ?",
				Integer.class, addendum.id())).isZero();
	}


	@Test
	void originalDocumentAndUnchangedDishPricesRemainImmutable() {
		String original = jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class,
				issued.id());
		jdbc.update("update dishes set standard_price = 9000000");
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(21));
		assertThat(confirm(addendum).status()).isEqualTo(AddendumStatus.APPLIED);
		assertThat(addendum.after().dishes().getFirst().standardUnitPriceSnapshot()).isEqualByComparingTo("1000000");
		assertThat(
				jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class, issued.id()))
				.isEqualTo(original);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class,
				issued.issuedMeals().getLast().mealId())).isEqualTo(20);
	}


	@Test
	void verifiedFundsRemainRecordedWhenCapacityIsLostBeforeFunding() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(24));
		confirm(addendum);
		jdbc.update("update equipment_types set owned = 0, ready = 0 where name = 'Activation gear'");
		extra("funds-after-loss");
		assertThat(jdbc.queryForObject(
				"select sum(amount) from payment_transactions where reference_code = 'funds-after-loss'",
				BigDecimal.class)).isEqualByComparingTo("2000000");
		role("CONSULTANT");
		assertThat(contracts.addendum(addendum.id()).status()).isEqualTo(AddendumStatus.AWAITING_EXTRA_DEPOSIT);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(20);
	}


	@Test
	void addendumDepositCanBeFundedByVerifiedSePayReceipt() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(24));
		confirm(addendum);
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new mastercookvn.mastercookvn.payments.PaymentDtos.OnlinePaymentInput(new BigDecimal("2000000"), meal,
						addendum.id()));
		var code = jdbc.queryForObject("select provider_code from online_payment_requests where id = ?", String.class,
				request.requestId());
		payments.notification("Apikey local-test-only-sepay-key",
				new mastercookvn.mastercookvn.payments.PaymentDtos.PaymentNotification(901234L, "MBBank",
						"2027-01-02 01:00:00", "123456789", code, code, "in", new BigDecimal("2000000"),
						"BANK-ADDENDUM-901234", BigDecimal.ZERO, null, null));
		assertThat(contracts.addendum(addendum.id()).status()).isEqualTo(AddendumStatus.APPLIED);
		assertThat(jdbc.queryForObject("select serving_tables from meals where id = ?", Integer.class, meal))
				.isEqualTo(24);
	}


	@Test
	void increaseIsRejectedBeforeCreatingAnUnfulfillableAddendum() {
		jdbc.update("update equipment_types set owned = 0, ready = 0 where name = 'Activation gear'");
		assertThatThrownBy(() -> contracts.createAddendum(meal, UUID.randomUUID(), change(21)))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from addenda where meal_id = ?", Integer.class, meal)).isZero();
	}


	@Test
	void explicitConfirmationRejectsAChangedMealBeforeRecordingConsent() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(21));
		jdbc.update("update meals set status = 'PREPARING' where id = ?", meal);
		entities.clear();
		assertThatThrownBy(() -> confirm(addendum)).isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from document_confirmations where addendum_id = ?",
				Integer.class, addendum.id())).isZero();
	}


	@Test
	void appliedConfirmationReplayDoesNotReapplyOrRecheckElapsedDeadlines() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(21));
		assertThat(confirm(addendum).status()).isEqualTo(AddendumStatus.APPLIED);
		moveStart(2);
		assertThat(confirm(addendum).status()).isEqualTo(AddendumStatus.APPLIED);
		assertThat(contracts.contract(issued.id()).currentTotalValue()).isEqualByComparingTo("41000000");
	}


	@Test
	void paperConfirmationRequiresMatchingVersionAndAddendumEvidence() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(21));
		var evidence = UUID.randomUUID();
		jdbc.update(
				"""
						insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at,purpose)
						values (?,?, 'signed.pdf','application/pdf',10,?,?,'SIGNED_CONTRACT')
						""",
				evidence, "test/" + evidence, ACTOR, NOW);
		assertThatThrownBy(() -> contracts.paperAddendum(addendum.id(),
				new PaperConfirmation("Khách hàng", NOW, evidence, addendum.contentVersion())))
				.isInstanceOf(IllegalArgumentException.class);
		jdbc.update("update attachments set purpose = 'SIGNED_ADDENDUM' where id = ?", evidence);
		entities.clear();
		assertThatThrownBy(() -> contracts.paperAddendum(addendum.id(),
				new PaperConfirmation("Khách hàng", NOW, evidence, "stale"))).isInstanceOf(ApplicationException.class);
		var applied = contracts.paperAddendum(addendum.id(),
				new PaperConfirmation("Khách hàng", NOW, evidence, addendum.contentVersion()));
		assertThat(applied.status()).isEqualTo(AddendumStatus.APPLIED);
		assertThat(applied.confirmation().signedAttachmentId()).isEqualTo(evidence);
	}


	@Test
	void addendumReadsAndConfirmationCannotCrossCustomerOwnership() {
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(), change(21));
		var stranger = UUID.randomUUID();
		jdbc.update("insert into customers(id,name,phone) values (?,'Khách khác','0900567893')", stranger);
		jdbc.update("update accounts set customer_id = ? where id = ?", stranger, ACTOR);
		entities.clear();
		role("CUSTOMER");
		assertThatThrownBy(() -> contracts.addenda(issued.id(), null, null,
				new mastercookvn.mastercookvn.api.ApiTypes.PageQuery(0, 20, null)))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> contracts.addendum(addendum.id())).isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> confirm(addendum)).isInstanceOf(ApplicationException.class);
	}


	private AddendumView confirm(AddendumView value) {
		role("CUSTOMER");
		return contracts.confirmAddendum(value.id(), new OnlineConfirmation(true, value.contentVersion()));
	}


	private void extra(String reference) {
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("2000000"), ManualPaymentMethod.CASH, NOW, reference, null,
						List.of(new AllocationInput(meal, new BigDecimal("2000000")))));
	}


	private AddendumInput change(int tables) {
		return new AddendumInput(tables, List.of(), "Điều chỉnh bàn");
	}


	private void moveStart(int days) {
		var start = NOW.plusDays(days);
		jdbc.update("""
				update meals set starts_at = ?, ends_at = ?, equipment_starts_at = ?, equipment_ends_at = ?
				where id = ?
				""", start, start.plusHours(3), start, start.plusHours(15), meal);
		entities.clear();
	}


	private Dish replacement() {
		var current = entities.find(Dish.class, issued.issuedMeals().getFirst().dishes().getFirst().dishId());
		var dish = new Dish();
		dish.setName("Món mới");
		dish.setCategory(current.getCategory());
		dish.setAvailable(true);
		dish.setStandardPrice(new BigDecimal("2000000"));
		entities.persist(dish);
		entities.flush();
		return dish;
	}
}
