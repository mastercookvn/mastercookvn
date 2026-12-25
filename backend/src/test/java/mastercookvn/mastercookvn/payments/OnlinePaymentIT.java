package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.PaymentStatus;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import mastercookvn.mastercookvn.contracts.ContractDtos.OnlineConfirmation;
import mastercookvn.mastercookvn.api.ApiTypes.ContractStatus;

@SpringBootTest(properties = {"app.sepay.account-number=123456789", "app.sepay.bank=MBBank",
		"app.sepay.webhook-api-key=local-test-only-sepay-key-not-a-real-secret"})
class OnlinePaymentIT extends ContractWorkflowFixture {
	@Test
	void requestExpiresAfterFifteenMinutes() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(), input(null, null));
		assertThat(request.expiresAt().toInstant()).isEqualTo(NOW.plusMinutes(15).toInstant());
		assertThat(request.status()).isEqualTo(PaymentStatus.PENDING);
		assertThat(request.qrPayload()).contains("https://vietqr.app/img?", "amount=100000", "acc=123456789");
		jdbc.update("update online_payment_requests set expires_at = ? where id = ?", NOW, request.requestId());
		assertThat(payments.onlineStatus(request.requestId()).status()).isEqualTo(PaymentStatus.FAILED);
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
	}


	@Test
	void rejectsForeignMealOrAddendum() {
		role("CUSTOMER");
		assertThatThrownBy(() -> payments.online(issued.id(), UUID.randomUUID(), input(UUID.randomUUID(), null)))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> payments.online(issued.id(), UUID.randomUUID(), input(null, UUID.randomUUID())))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from online_payment_requests where contract_id = ?",
				Integer.class, issued.id())).isZero();
	}


	@Test
	void requestReplayIsStableAndChangedPayloadConflicts() {
		role("CUSTOMER");
		var key = UUID.randomUUID();
		var original = payments.online(issued.id(), key, input(null, null));
		assertThat(payments.online(issued.id(), key, input(null, null))).isEqualTo(original);
		assertThatThrownBy(
				() -> payments.online(issued.id(), key, new OnlinePaymentInput(new BigDecimal("150000"), null, null)))
				.isInstanceOf(ApplicationException.class).hasMessageContaining("nội dung khác");
	}


	@Test
	void strangerCannotReadAnOnlineRequest() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(), input(null, null));
		var other = new mastercookvn.mastercookvn.accounts.Customer();
		other.setName("Khách khác");
		other.setPhone("0900567892");
		entities.persist(other);
		entities.flush();
		jdbc.update("update accounts set customer_id = ? where id = ?", other.getId(), ACTOR);
		entities.clear();
		assertThatThrownBy(() -> payments.onlineStatus(request.requestId())).isInstanceOf(ApplicationException.class);
	}


	@Test
	void notificationRequiresValidSignature() {
		assertThatThrownBy(() -> payments.notification("Apikey forged", event("MC" + "0".repeat(25), 1, "100000")))
				.isInstanceOf(BadCredentialsException.class);
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
	}


	@Test
	void amountOrReferenceMismatchDoesNotCollect() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(), input(null, null));
		assertThatThrownBy(
				() -> payments.notification(authentication(), event(request.providerReference(), 2, "99999")))
				.isInstanceOf(ApplicationException.class);
		assertThatThrownBy(() -> payments.notification(authentication(), event("MC" + "0".repeat(25), 3, "100000")))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
	}


	@Test
	void replayedNotificationsRecordOnceAndPendingCannotUndoSuccess() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		var request = payments.online(issued.id(), UUID.randomUUID(), input(null, null));
		var event = event(request.providerReference(), 4, "100000");
		payments.notification(authentication(), event);
		payments.notification(authentication(), event);
		assertThat(payments.onlineStatus(request.requestId()).status()).isEqualTo(PaymentStatus.SUCCEEDED);
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.ACTIVE);
		assertThat(contracts.contract(issued.id()).paid()).isEqualByComparingTo("100000");
		jdbc.update("update online_payment_requests set expires_at = ? where id = ?", NOW, request.requestId());
		assertThat(payments.onlineStatus(request.requestId()).status()).isEqualTo(PaymentStatus.SUCCEEDED);
	}


	@Test
	void lateSuccessRecordsMoneyAndRefundDue() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(), input(null, null));
		expireAtBoundary();
		payments.notification(authentication(), event(request.providerReference(), 5, "100000"));
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.EXPIRED);
		assertThat(jdbc.queryForObject("""
				select sum(o.amount) from payment_refund_obligations o
				join payment_allocations a on a.id = o.allocation_id
				join payment_transactions t on t.id = a.transaction_id where t.contract_id = ?
				""", BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
		assertThat(jdbc.queryForObject(
				"select count(*) from equipment_reservations where status = 'CONFIRMED' and meal_id in (select id from meals where order_id = ?)",
				Integer.class, issued.orderId())).isZero();
	}


	private static String authentication() {
		return "Apikey local-test-only-sepay-key-not-a-real-secret";
	}


	@Test
	void statusReloadsSuccessCommittedWhileWaitingForTheContractLock() {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(), input(null, null));
		var context = org.mockito.Mockito.mock(OnlineRequestContext.class);
		org.mockito.Mockito.when(context.now()).thenReturn(NOW);
		org.mockito.Mockito.doAnswer(invocation -> {
			payments.notification(authentication(), event(request.providerReference(), 91, "100000"));
			return null;
		}).when(context).readable(issued.id());
		var reader = new OnlinePayments(context, onlineRequests, onlinePolicy, json);
		assertThat(reader.status(request.requestId()).status()).isEqualTo(PaymentStatus.SUCCEEDED);
	}


	@Test
	void requestedDepositMustCoverTheSelectedUnpaidMinimum() {
		role("CUSTOMER");
		assertThatThrownBy(() -> payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("99999"), null, null)))
				.isInstanceOf(PaymentValidationException.class);
		assertThatThrownBy(() -> payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("49999"), issued.issuedMeals().getFirst().mealId(), null)))
				.isInstanceOf(PaymentValidationException.class);
		assertThat(jdbc.queryForObject("select count(*) from online_payment_requests where contract_id = ?",
				Integer.class, issued.id())).isZero();
	}


	@Test
	void remainingDepositFundsUnpaidMealsBeforeAdditionalPrepayment() {
		role("ACCOUNTANT");
		var firstMeal = issued.issuedMeals().getFirst().mealId();
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("20000"),
						mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod.CASH, NOW, "partial-before-QR", null,
						java.util.List.of(new AllocationInput(firstMeal, new BigDecimal("20000")))));
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("80000"), null, null));
		payments.notification(authentication(), event(request.providerReference(), 92, "80000"));
		assertThat(contracts.contract(issued.id()).paid()).isEqualByComparingTo("100000");
		assertThat(contracts.contract(issued.id()).status()).isEqualTo(ContractStatus.ACTIVE);
	}

	@org.springframework.beans.factory.annotation.Autowired
	private OnlinePaymentRequestRepository onlineRequests;

	@org.springframework.beans.factory.annotation.Autowired
	private OnlineRequestPolicy onlinePolicy;

	@org.springframework.beans.factory.annotation.Autowired
	private tools.jackson.databind.json.JsonMapper json;


	private static PaymentNotification event(String code, long id, String amount) {
		return new PaymentNotification(id, "MBBank", "2027-01-02 01:00:00", "123456789", code, "Transfer " + code, "in",
				new BigDecimal(amount), "BANK-" + id, null, null, null);
	}


	private static OnlinePaymentInput input(UUID meal, UUID addendum) {
		return new OnlinePaymentInput(new BigDecimal("100000"), meal, addendum);
	}
}
