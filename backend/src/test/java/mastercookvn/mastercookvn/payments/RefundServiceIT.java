package mastercookvn.mastercookvn.payments;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.attachments.AttachmentService;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RefundServiceIT extends ContractWorkflowFixture {
	@Autowired
	AttachmentService attachments;

	UUID meal;

	UUID evidence;

	@Override
	protected BigDecimal dishPrice() {
		return new BigDecimal("3000000");
	}


	@BeforeEach
	void prepareRefund() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("6000000"), ManualPaymentMethod.CASH, NOW,
						"PAID-" + UUID.randomUUID(), null, issued.issuedMeals().stream()
								.map(item -> new AllocationInput(item.mealId(), new BigDecimal("3000000"))).toList()));
		meal = issued.issuedMeals().getFirst().mealId();
		var old = issued.issuedMeals().getFirst().dishes().getFirst().dishId();
		var replacement = new Dish();
		replacement.setCategory(entities.find(Dish.class, old).getCategory());
		replacement.setName("Món thay");
		replacement.setStandardPrice(new BigDecimal("2000000"));
		replacement.setAvailable(true);
		entities.persist(replacement);
		entities.flush();
		role("CONSULTANT");
		var addendum = contracts.createAddendum(meal, UUID.randomUUID(),
				new AddendumInput(null,
						List.of(new DishReplacement(old, replacement.getId(), new BigDecimal("2000000"))),
						"Thỏa thuận giá mới"));
		role("CUSTOMER");
		contracts.confirmAddendum(addendum.id(), new OnlineConfirmation(true, addendum.contentVersion()));
		var cancellation = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(meal), "Không tổ chức"));
		contracts.confirmCancellation(cancellation.id(), UUID.randomUUID());
		evidence = UUID.randomUUID();
		jdbc.update(
				"""
						insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at,purpose)
						values (?,?,'refund.png','image/png',10,?,?,'REFUND_EVIDENCE')
						""",
				evidence, "refund-test/" + evidence, ACTOR, NOW);
		role("ACCOUNTANT");
		entities.clear();
	}


	@Test
	void refundAllocationsMustSumAndStayInContract() {
		assertThatThrownBy(() -> payments.refund(issued.id(), UUID.randomUUID(),
				refund("500000", List.of(new AllocationInput(meal, new BigDecimal("400000"))))))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> payments.refund(issued.id(), UUID.randomUUID(),
				refund("500000", List.of(new AllocationInput(UUID.randomUUID(), new BigDecimal("500000"))))))
				.isInstanceOf(ApplicationException.class);
		assertThat(
				jdbc.queryForObject("select count(*) from payment_transactions where type = 'REFUND'", Integer.class))
				.isZero();
	}


	@Test
	void refundCannotExceedCurrentDue() {
		var before = payments.refundDue(issued.id(), new PageQuery(null, null, null));
		assertThat(before.items()).hasSize(1);
		assertThat(before.items().getFirst().outstandingRefund()).isEqualByComparingTo("2000000");
		assertThatThrownBy(() -> payments.refund(issued.id(), UUID.randomUUID(), refund("2000001")))
				.isInstanceOf(ApplicationException.class);
		var paid = payments.refund(issued.id(), UUID.randomUUID(), refund("500000"));
		assertThat(paid.type()).isEqualTo(TransactionKind.REFUND);
		assertThat(paid.recordedById()).isEqualTo(ACTOR);
		assertThat(paid.evidenceAttachmentId()).isEqualTo(evidence);
		assertThat(
				payments.refundDue(issued.id(), new PageQuery(null, null, null)).items().getFirst().outstandingRefund())
				.isEqualByComparingTo("1500000");
	}


	@Test
	void refundRequiresCorrectPurposeEvidence() {
		jdbc.update("update attachments set purpose = 'PAYMENT_EVIDENCE' where id = ?", evidence);
		entities.clear();
		assertThatThrownBy(() -> payments.refund(issued.id(), UUID.randomUUID(), refund("500000")))
				.isInstanceOf(IllegalArgumentException.class);
		jdbc.update("delete from attachments where id = ?", evidence);
		entities.clear();
		assertThatThrownBy(() -> payments.refund(issued.id(), UUID.randomUUID(), refund("500000")))
				.isInstanceOf(ApplicationException.class);
	}


	@Test
	void sameKeyDoesNotRefundTwice() {
		var key = UUID.randomUUID();
		var input = refund("500000");
		var first = payments.refund(issued.id(), key, input);
		assertThat(payments.refund(issued.id(), key, input)).isEqualTo(first);
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where type = 'REFUND'",
				BigDecimal.class)).isEqualByComparingTo("500000");
	}


	@Test
	void sameKeyDifferentAmountConflicts() {
		var key = UUID.randomUUID();
		payments.refund(issued.id(), key, refund("500000"));
		assertThatThrownBy(() -> payments.refund(issued.id(), key, refund("400000")))
				.isInstanceOf(ApplicationException.class).hasMessageContaining("nội dung khác");
	}


	@Test
	void latePaymentIncreasesRefundDueForCancelledMeal() {
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("500000"), ManualPaymentMethod.CASH, NOW,
						"LATE-" + UUID.randomUUID(), null,
						List.of(new AllocationInput(meal, new BigDecimal("500000")))));
		assertThat(
				payments.refundDue(issued.id(), new PageQuery(null, null, null)).items().getFirst().outstandingRefund())
				.isEqualByComparingTo("2500000");
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, meal))
				.isEqualTo("CANCELLED");
	}


	@Test
	void strangerCannotReadDueOrRefundEvidence() {
		var stranger = UUID.randomUUID();
		jdbc.update("insert into customers(id,name,phone) values (?,'Khác','0900567897')", stranger);
		jdbc.update("update accounts set customer_id = ? where id = ?", stranger, ACTOR);
		entities.clear();
		role("CUSTOMER");
		assertThatThrownBy(() -> payments.refundDue(issued.id(), new PageQuery(null, null, null)))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
		var other = UUID.randomUUID();
		jdbc.update(
				"insert into accounts(id,phone,password_hash,display_name,status) values (?,'0900567896','fixture','Khác','ACTIVE')",
				other);
		jdbc.update("update attachments set uploaded_by_id = ? where id = ?", other, evidence);
		entities.clear();
		assertThatThrownBy(() -> attachments.attachment(evidence))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
	}


	private RefundInput refund(String amount) {
		return refund(amount, List.of(new AllocationInput(meal, new BigDecimal(amount))));
	}


	private RefundInput refund(String amount, List<AllocationInput> allocations) {
		return new RefundInput(new BigDecimal(amount), ManualPaymentMethod.CASH, NOW, "REFUND-" + UUID.randomUUID(),
				evidence, allocations);
	}
}
