package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.equipment.EquipmentOperations;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import mastercookvn.mastercookvn.booking.BookingDtos.*;

class CancellationServiceIT extends ContractWorkflowFixture {
	@Autowired
	EquipmentOperations equipment;

	@Test
	void cancellationKeepsIssuedEquipmentAndCleaningButCancelsAssignments() {
		paid();
		var meal = issued.issuedMeals().getFirst();
		var type = jdbc.queryForObject("select equipment_type_id from equipment_reservations where meal_id = ?",
				UUID.class, meal.mealId());
		jdbc.update("update meals set status = 'PREPARING' where id = ?", meal.mealId());
		entities.clear();
		role("STOREKEEPER");
		var issue = equipment.draft(meal.mealId(), new IssueInput(List.of(new IssueLineInput(type, 1))));
		equipment.issue(issue.id(), UUID.randomUUID());
		var staff = UUID.randomUUID();
		var assignment = UUID.randomUUID();
		jdbc.update(
				"insert into staff(id,name,phone,type,position,status) values (?,'Nhân viên','0900567898','TEMPORARY','SERVER','ACTIVE')",
				staff);
		jdbc.update("""
				insert into staff_assignments(id,meal_id,staff_id,position,task,starts_at,ends_at,status,assigned_by_id)
				values (?,?,?,'SERVER','Phục vụ',?,?,'ASSIGNED',?)
				""", assignment, meal.mealId(), staff, meal.startsAt().minusHours(3), meal.endsAt(), ACTOR);
		var window = jdbc.queryForMap("select starts_at,ends_at from equipment_reservations where meal_id = ?",
				meal.mealId());
		role("CUSTOMER");
		var preview = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(), oneMeal());
		contracts.confirmCancellation(preview.id(), UUID.randomUUID());
		assertThat(jdbc.queryForObject("select status from staff_assignments where id = ?", String.class, assignment))
				.isEqualTo("CANCELLED");
		assertThat(jdbc.queryForObject("select issued from equipment_reservations where meal_id = ?", Boolean.class,
				meal.mealId())).isTrue();
		assertThat(jdbc.queryForObject("select status from equipment_reservations where meal_id = ?", String.class,
				meal.mealId())).isEqualTo("CONFIRMED");
		assertThat(jdbc.queryForMap("select starts_at,ends_at from equipment_reservations where meal_id = ?",
				meal.mealId())).isEqualTo(window);
		assertThat(jdbc.queryForObject("select in_use from equipment_types where id = ?", Integer.class, type))
				.isEqualTo(1);
		assertThat(
				jdbc.queryForObject("select count(*) from count_reports where issue_id = ?", Integer.class, issue.id()))
				.isZero();
		role("STOREKEEPER");
		entities.clear();
		equipment.count(issue.id(), UUID.randomUUID(), new CountInput(NOW, true,
				List.of(new CountLineInput(issue.lines().getFirst().id(), 1, 0, 0, 0, null))));
		assertThat(jdbc.queryForObject("select status from meals where id = ?", String.class, meal.mealId()))
				.isEqualTo("CANCELLED");
		assertThat(jdbc.queryForObject("select in_use from equipment_types where id = ?", Integer.class, type))
				.isZero();
		assertThat(jdbc.queryForMap("select starts_at,ends_at from equipment_reservations where meal_id = ?",
				meal.mealId())).isEqualTo(window);
	}


	@Test
	void pendingOrderWithdrawalRequiresAllMealsAndNoContract() {
		role("CUSTOMER");
		var original = issued.issuedMeals().getFirst();
		var input = MealInput.builder().eventType("Tiệc").address("Địa chỉ").startsAt(original.startsAt())
				.endsAt(original.endsAt()).servingTables(1).setupTables(1).setupChairs(10)
				.dishIds(List.of(original.dishes().getFirst().dishId())).services(List.of()).build();
		var pending = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(input, input)));
		assertThatThrownBy(() -> contracts.requestCancellation(pending.id(), UUID.randomUUID(),
				new CancellationInput(List.of(pending.meals().getFirst().id()), "Rút một phần")))
				.isInstanceOf(ApplicationException.class);
		var result = contracts.requestCancellation(pending.id(), UUID.randomUUID(),
				new CancellationInput(pending.meals().stream().map(MealView::id).toList(), "Rút toàn bộ"));
		assertThat(result.confirmed()).isTrue();
		assertThat(result.totalRefund()).isZero();
		assertThat(
				jdbc.queryForObject("select count(*) from contracts where order_id = ?", Integer.class, pending.id()))
				.isZero();
	}


	@Test
	void noShowIsAllowedOnlyAtStartAndKeepsAgreedChargeSeparate() {
		paid();
		role("CONSULTANT");
		var meal = issued.issuedMeals().getFirst().mealId();
		var input = new NoShowInput("Không đến", new BigDecimal("10000"), "Chi phí nấu thêm đã thỏa thuận");
		assertThatThrownBy(() -> contracts.noShow(meal, UUID.randomUUID(), input))
				.isInstanceOf(ApplicationException.class);
		jdbc.update("update meals set starts_at = ?,ends_at = ? where id = ?", NOW, NOW.plusHours(3), meal);
		entities.clear();
		var key = UUID.randomUUID();
		var value = contracts.noShow(meal, key, input);
		assertThat(value.retainedAmount()).isEqualByComparingTo("50000");
		assertThat(value.agreedAdditionalCharge()).isEqualByComparingTo("10000");
		assertThat(value.refundAmount()).isZero();
		assertThat(contracts.noShow(meal, key, input)).isEqualTo(value);
	}


	@Test
	void financialReadRoleDoesNotGrantCancellationOfAnotherCustomer() {
		var foreign = UUID.randomUUID();
		jdbc.update("insert into customers(id,name,phone) values (?,'Khách khác','0900567899')", foreign);
		jdbc.update("update accounts set customer_id = ? where id = ?", foreign, ACTOR);
		entities.clear();
		org.springframework.security.core.context.SecurityContextHolder.getContext()
				.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
						"actor", "unused", org.springframework.security.core.authority.AuthorityUtils
								.createAuthorityList("ROLE_CUSTOMER", "ROLE_ACCOUNTANT")));
		assertThatThrownBy(() -> contracts.requestCancellation(issued.orderId(), UUID.randomUUID(), oneMeal()))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from cancellation_requests where order_id = ?", Integer.class,
				issued.orderId())).isZero();
	}


	@Test
	void noDepositCancellationIsImmediateAndSameKeyReplays() {
		role("CUSTOMER");
		var input = new CancellationInput(issued.issuedMeals().stream().map(ContractMealSnapshot::mealId).toList(),
				"Đổi kế hoạch");
		var key = UUID.randomUUID();
		var value = contracts.requestCancellation(issued.orderId(), key, input);
		assertThat(value.confirmed()).isTrue();
		assertThat(contracts.requestCancellation(issued.orderId(), key, input).id()).isEqualTo(value.id());
		assertThat(jdbc.queryForObject("select status from orders where id = ?", String.class, issued.orderId()))
				.isEqualTo("CANCELLED");
		assertThat(jdbc.queryForObject(
				"select count(*) from equipment_reservations where status = 'RELEASED' and meal_id in (select id from meals where order_id = ?)",
				Integer.class, issued.orderId())).isEqualTo(2);
	}


	@Test
	void cancellationOfOneMealDoesNotChangeAnotherAndConfirmationIsIdempotent() {
		paid();
		role("CUSTOMER");
		var value = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(), oneMeal());
		assertThat(value.confirmed()).isFalse();
		assertThat(value.totalRetained()).isEqualByComparingTo("50000");
		var key = UUID.randomUUID();
		assertThat(contracts.confirmCancellation(value.id(), key).confirmed()).isTrue();
		assertThat(contracts.confirmCancellation(value.id(), key).confirmed()).isTrue();
		assertThat(jdbc.queryForObject(
				"select count(*) from meal_cancellations where meal_id in (select id from meals where order_id = ?)",
				Integer.class, issued.orderId())).isEqualTo(1);
		assertThat(jdbc.queryForObject("select count(*) from meals where order_id = ? and status = 'CONFIRMED'",
				Integer.class, issued.orderId())).isEqualTo(1);
	}


	@Test
	void fifteenMinutePreviewExpiresAtBoundaryAndFinancialChangesRequireNewPreview() {
		paid();
		role("CUSTOMER");
		var value = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(), oneMeal());
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("second-payment"));
		role("CUSTOMER");
		assertThatThrownBy(() -> contracts.confirmCancellation(value.id(), UUID.randomUUID()))
				.isInstanceOf(ApplicationException.class);
		var fresh = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(), oneMeal());
		assertThat(fresh.totalRefund()).isEqualByComparingTo("50000");
		jdbc.update("update cancellation_requests set requested_at = ?,expires_at = ? where id = ?",
				NOW.minusMinutes(15), NOW, fresh.id());
		assertThatThrownBy(() -> contracts.confirmCancellation(fresh.id(), UUID.randomUUID()))
				.isInstanceOf(ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from meal_cancellations", Integer.class)).isZero();
	}


	@Test
	void sameKeyDifferentPayloadConflictsAndServiceCannotBeCancelled() {
		role("CUSTOMER");
		var key = UUID.randomUUID();
		contracts.requestCancellation(issued.orderId(), key, oneMeal());
		assertThatThrownBy(() -> contracts.requestCancellation(issued.orderId(), key,
				new CancellationInput(oneMeal().mealIds(), "Khác"))).isInstanceOf(ApplicationException.class);
		var other = issued.issuedMeals().get(1).mealId();
		jdbc.update("update meals set status = 'SERVING' where id = ?", other);
		entities.clear();
		assertThatThrownBy(() -> contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(other), "Không được"))).isInstanceOf(ApplicationException.class);
	}


	private void paid() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("first-payment"));
	}


	private CancellationInput oneMeal() {
		return new CancellationInput(List.of(issued.issuedMeals().getFirst().mealId()), "Hủy một bữa");
	}
}
