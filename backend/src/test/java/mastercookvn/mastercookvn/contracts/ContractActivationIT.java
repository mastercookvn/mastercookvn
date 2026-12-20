package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.ContractStatus;
import mastercookvn.mastercookvn.application.ApplicationException;
import org.junit.jupiter.api.Test;

class ContractActivationIT extends ContractWorkflowFixture {
	@Test
	void confirmThenPayEqualsPayThenConfirm() {
		role("CUSTOMER");
		var confirmed = contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		assertThat(confirmed.status()).isEqualTo(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT);
		assertThat(confirmed.confirmation().confirmedById()).isEqualTo(ACTOR);
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("confirm-first-" + UUID.randomUUID()));
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.ACTIVE);
		assertThat(jdbc.queryForObject("select count(*) from meals where order_id = ? and status = 'CONFIRMED'",
				Integer.class, issued.orderId())).isEqualTo(2);
		assertThat(jdbc.queryForObject("""
				select count(*) from equipment_reservations r join meals m on m.id = r.meal_id
				where m.order_id = ? and r.status = 'CONFIRMED' and r.temporary_expires_at is null
				""", Integer.class, issued.orderId())).isEqualTo(2);
	}


	@Test
	void paymentBeforeConfirmationAlsoActivates() {
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("pay-first-" + UUID.randomUUID()));
		assertThat(contracts.contract(issued.id()).status())
				.isEqualTo(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT);
		role("CUSTOMER");
		var result = contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		assertThat(result.status()).isEqualTo(ContractStatus.ACTIVE);
		assertThat(result.paid()).isEqualByComparingTo("100000");
		assertThat(result.balance()).isEqualByComparingTo("100000");
		assertThat(contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion())).confirmation()
				.id()).isEqualTo(result.confirmation().id());
	}


	@Test
	void staleContentVersionConflicts() {
		role("CUSTOMER");
		assertThatThrownBy(() -> contracts.confirm(issued.id(), new OnlineConfirmation(true, "old-version")))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from document_confirmations where contract_id = ?",
				Integer.class, issued.id())).isZero();
	}


	@Test
	void wrongCustomerCannotConfirm() {
		jdbc.update("update accounts set customer_id = null where id = ?", ACTOR);
		entities.clear();
		role("CUSTOMER");
		assertThatThrownBy(() -> contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion())))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
	}


	@Test
	void paperNeedsCompletedCorrectPurposeAttachment() {
		role("CONSULTANT");
		var attachment = UUID.randomUUID();
		var input = new PaperConfirmation("Người ký", NOW, attachment, issued.contentVersion());
		assertThatThrownBy(() -> contracts.paper(issued.id(), input)).isInstanceOf(ApplicationException.class);
		jdbc.update(
				"""
						insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at,purpose)
						values (?,?,'image.png','image/png',10,?,?,'DISH_IMAGE')
						""",
				attachment, "activation/" + attachment, ACTOR, NOW);
		assertThatThrownBy(() -> contracts.paper(issued.id(), input)).isInstanceOf(IllegalArgumentException.class);
		jdbc.update("update attachments set purpose = 'SIGNED_CONTRACT' where id = ?", attachment);
		entities.clear();
		assertThat(contracts.paper(issued.id(), input).confirmation().signedAttachmentId()).isEqualTo(attachment);
	}


	@Test
	void expiryAtBoundaryCannotPromoteHolds() {
		expireAtBoundary();
		role("CUSTOMER");
		assertThatThrownBy(() -> contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion())))
				.isInstanceOf(ApplicationException.class);
		role("CONSULTANT");
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.EXPIRED);
	}
}
