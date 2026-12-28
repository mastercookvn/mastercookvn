package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.api.ApiTypes.MealProgress;
import mastercookvn.mastercookvn.equipment.EquipmentOperations;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import mastercookvn.mastercookvn.staffing.StaffingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest(properties = {"app.sepay.account-number=123456789", "app.sepay.bank=MBBank",
		"app.sepay.webhook-api-key=local-test-only-sepay-key"})
class SettlementWorkflowIT extends ContractWorkflowFixture {
	@Autowired
	StaffingService staffing;

	@Autowired
	EquipmentOperations equipment;

	@Override
	protected BigDecimal dishPrice() {
		return new BigDecimal("10000000");
	}


	@Override
	protected BigDecimal compensationPrice() {
		return new BigDecimal("100000");
	}


	@Test
	void servedBalanceIncludesCompensationAndRefunds() throws Exception {
		activate();
		var meal = first();
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("500000"), meal, null));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("5000000"), ManualPaymentMethod.CASH, NOW, "SERVED-BALANCE", null,
						List.of(new AllocationInput(meal, new BigDecimal("5000000")))));
		var issue = issue();
		step(MealProgress.START_SERVICE);
		step(MealProgress.FINISH_SERVICE);
		role("ACCOUNTANT");
		http().perform(post("/api/v1/meals/{id}/settlement/closure", meal).header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(status().isConflict());
		role("STOREKEEPER");
		equipment.count(issue.id(), UUID.randomUUID(), new CountInput(NOW, true,
				List.of(new CountLineInput(issue.lines().getFirst().id(), 0, 0, 1, 1, "Mất"))));
		payments.notification("Apikey local-test-only-sepay-key",
				new PaymentNotification(812346L, "MBBank", "2027-01-02 01:00:00", "123456789",
						request.providerReference(), request.providerReference(), "in", new BigDecimal("500000"),
						"SERVED-LATE-BANK", BigDecimal.ZERO, null, null));
		role("ACCOUNTANT");
		var value = contracts.settlement(meal);
		assertThat(value.currentValue()).isEqualByComparingTo("10000000");
		assertThat(value.compensation()).isEqualByComparingTo("100000");
		assertThat(value.payments()).isEqualByComparingTo("10500000");
		assertThat(value.balance()).isEqualByComparingTo("-400000");
		assertThat(jdbc.queryForObject("""
				select f.amount from payment_refund_obligations f
				join payment_allocations a on a.id = f.allocation_id
				where a.meal_id = ?
				""", BigDecimal.class, meal)).isEqualByComparingTo("400000");
		http().perform(get("/api/v1/meals/{id}/settlement", meal)).andExpect(status().isOk())
				.andExpect(jsonPath("$.balance").value(-400000));
		http().perform(post("/api/v1/meals/{id}/settlement/closure", meal).header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(status().isConflict());
		var evidence = UUID.randomUUID();
		jdbc.update(
				"""
						insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at,purpose)
						values (?,?,'refund.png','image/png',10,?,?,'REFUND_EVIDENCE')
						""",
				evidence, "settlement-test/" + evidence, ACTOR, NOW);
		payments.refund(issued.id(), UUID.randomUUID(),
				new RefundInput(new BigDecimal("400000"), ManualPaymentMethod.CASH, NOW, "SERVED-REFUND", evidence,
						List.of(new AllocationInput(meal, new BigDecimal("400000")))));
		assertThat(contracts.settlement(meal).balance()).isZero();
		http().perform(post("/api/v1/meals/{id}/settlement/closure", meal).header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.closed").value(true));
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, meal))
				.isEqualTo("COMPLETED");
	}


	@Test
	void canCollectConfirmedEquipmentCompensationInTheSettlementBalance() {
		activate();
		var meal = first();
		var issue = issue();
		step(MealProgress.START_SERVICE);
		step(MealProgress.FINISH_SERVICE);
		role("STOREKEEPER");
		equipment.count(issue.id(), UUID.randomUUID(), new CountInput(NOW, true,
				List.of(new CountLineInput(issue.lines().getFirst().id(), 0, 0, 1, 1, "Mất"))));
		var balance = new BigDecimal("5100000");
		role("CUSTOMER");
		assertThat(
				payments.online(issued.id(), UUID.randomUUID(), new OnlinePaymentInput(balance, meal, null)).amount())
				.isEqualByComparingTo(balance);
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), new ManualPaymentInput(balance, ManualPaymentMethod.CASH, NOW,
				"SERVED-COMPENSATION", null, List.of(new AllocationInput(meal, balance))));
		assertThat(contracts.settlement(meal).balance()).isZero();
	}


	@Test
	void cancelledIssuedMealAutoClosesOnlyAfterItsCount() throws Exception {
		activate();
		var issue = issue();
		role("CUSTOMER");
		var request = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(first()), "Hủy sau chuẩn bị"));
		contracts.confirmCancellation(request.id(), UUID.randomUUID());
		assertThat(contracts.settlement(first()).equipmentCountComplete()).isFalse();
		assertThat(contracts.settlement(first()).closed()).isFalse();
		role("ACCOUNTANT");
		http().perform(
				post("/api/v1/meals/{id}/settlement/closure", first()).header("Idempotency-Key", UUID.randomUUID()))
				.andExpect(status().isConflict());
		entities.clear();
		role("STOREKEEPER");
		equipment.count(issue.id(), UUID.randomUUID(), new CountInput(NOW, true,
				List.of(new CountLineInput(issue.lines().getFirst().id(), 1, 0, 0, 0, null))));
		role("ACCOUNTANT");
		http().perform(get("/api/v1/meals/{id}/settlement", first())).andExpect(status().isOk())
				.andExpect(jsonPath("$.closed").value(true)).andExpect(jsonPath("$.balance").value(0));
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, first()))
				.isEqualTo("CANCELLED");
	}


	private UUID first() {
		return issued.issuedMeals().getFirst().mealId();
	}


	private void activate() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(),
				new ManualPaymentInput(new BigDecimal("10000000"), ManualPaymentMethod.CASH, NOW, "SERVED-DEPOSIT",
						null, issued.issuedMeals().stream()
								.map(meal -> new AllocationInput(meal.mealId(), new BigDecimal("5000000"))).toList()));
	}


	private IssueView issue() {
		step(MealProgress.START_PREPARATION);
		role("STOREKEEPER");
		var type = jdbc.queryForObject("select equipment_type_id from meal_manual_equipment where meal_id = ?",
				UUID.class, first());
		var issue = equipment.draft(first(), new IssueInput(List.of(new IssueLineInput(type, 1))));
		return equipment.issue(issue.id(), UUID.randomUUID());
	}


	private void step(MealProgress action) {
		role("CONSULTANT");
		staffing.progress(first(), UUID.randomUUID(), new ProgressInput(action));
	}


	private MockMvc http() {
		return MockMvcBuilders.standaloneSetup(new ContractController(contracts))
				.setControllerAdvice(new ApiExceptionHandler()).build();
	}
}
