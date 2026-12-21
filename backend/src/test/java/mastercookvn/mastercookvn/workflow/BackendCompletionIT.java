package mastercookvn.mastercookvn.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BackendCompletionIT extends BackendWorkflowFixture {
	@Test
	void multiMealServedJourneyReconcilesAllLedgers() throws Exception {
		submit();
		activate();
		for (int index = 0; index < meals.size(); index++) {
			command("/meals/" + meals.get(index) + "/staff-assignments",
					Map.of("staffId", staff.get(index), "position", "SERVER", "task", "Phục vụ", "startsAt",
							"2027-01-12T08:00:00+07:00", "endsAt", "2027-01-12T14:00:00+07:00"));
			finish(meals.get(index), prepareIssue(meals.get(index)));
		}
		pay(50000, 50000);
		for (var meal : meals) {
			assertThat(command("/meals/" + meal + "/settlement/closure", null).get("balance").decimalValue()).isZero();
		}
		assertThat(read("/contracts/" + id(contract)).get("status").asText()).isEqualTo("COMPLETED");
		token = customer.accessToken();
		command("/meals/" + meals.getFirst() + "/review", Map.of("rating", 5, "comment", "Tốt"));
		token = manager.accessToken();
		var totals = read("/reports/revenue?from=2027-01-01&to=2027-01-31&eventType=" + event).get("totals");
		assertThat(totals.get("dishRevenue").decimalValue()).isEqualByComparingTo("200000");
		assertThat(totals.get("payments").decimalValue()).isEqualByComparingTo("200000");
		assertThat(jdbc.queryForObject("select ready from equipment_types where id=?", Integer.class, equipment))
				.isEqualTo(4);
		http.perform(get("/api/v1/contracts/" + id(contract))).andExpect(status().isUnauthorized());
	}


	@Test
	void addendumAndPartialCancellationJourneyReconciles() throws Exception {
		submit();
		activate();
		var addendum = command("/meals/" + meals.getFirst() + "/addenda",
				Map.of("servingTables", 2, "dishReplacements", List.of(), "reason", "Thêm bàn"));
		token = customer.accessToken();
		assertThat(command("/addenda/" + id(addendum) + "/online-confirmation",
				Map.of("accepted", true, "contentVersion", addendum.get("contentVersion").asText())).get("status")
				.asText()).isEqualTo("APPLIED");
		cancel(List.of(meals.get(1)));
		token = manager.accessToken();
		finish(meals.getFirst(), prepareIssue(meals.getFirst()));
		pay(150000, 0);
		command("/meals/" + meals.getFirst() + "/settlement/closure", null);
		var cancelled = read("/meals/" + meals.get(1) + "/settlement");
		assertThat(cancelled.get("totalPayable").decimalValue()).isEqualByComparingTo("50000");
		assertThat(cancelled.get("closed").asBoolean()).isTrue();
		assertThat(read("/contracts/" + id(contract)).get("status").asText()).isEqualTo("COMPLETED");
	}


	@Test
	void expiredContractLateFundsRequireRefundNotCapacity() throws Exception {
		submit();
		clock.value = clock.instant().plus(Duration.ofHours(25));
		manager = login(managerPhone);
		token = manager.accessToken();
		assertThat(read("/contracts/" + id(contract)).get("status").asText()).isEqualTo("EXPIRED");
		pay(10000, 0);
		var due = read("/refund-obligations?contractId=" + id(contract));
		assertThat(due.get("items").get(0).get("outstandingRefund").decimalValue()).isEqualByComparingTo("10000");
		var proof = evidence();
		command("/contracts/" + id(contract) + "/refunds",
				Map.of("amount", 10000, "method", "CASH", "occurredAt", now(), "referenceCode", UUID.randomUUID(),
						"evidenceAttachmentId", proof, "allocations",
						List.of(Map.of("mealId", meals.getFirst(), "amount", 10000))));
		assertThat(read("/refund-obligations?contractId=" + id(contract)).get("totalElements").asLong()).isZero();
		assertThat(jdbc.queryForObject("""
				select count(*) from equipment_reservations r join meals m on m.id=r.meal_id
				where m.order_id=? and r.status<>'RELEASED'
				""", Long.class, order)).isZero();
		assertThat(read("/contracts/" + id(contract)).get("status").asText()).isEqualTo("EXPIRED");
	}


	@Test
	void cancelledAfterIssueStillCountsAndSettles() throws Exception {
		submit();
		activate();
		var issue = prepareIssue(meals.getFirst());
		cancel(List.of(meals.getFirst()));
		token = manager.accessToken();
		assertThat(read("/meals/" + meals.getFirst() + "/settlement").get("closed").asBoolean()).isFalse();
		count(issue);
		var settled = read("/meals/" + meals.getFirst() + "/settlement");
		assertThat(settled.get("closed").asBoolean()).isTrue();
		assertThat(settled.get("balance").decimalValue()).isZero();
		assertThat(read("/meals/" + meals.getFirst()).get("status").asText()).isEqualTo("CANCELLED");
		assertThat(jdbc.queryForObject("select in_use from equipment_types where id=?", Integer.class, equipment))
				.isZero();
	}


	@Test
	void twoMonthCloseReopenAndReportsRemainConsistent() throws Exception {
		submit();
		activate();
		for (var meal : meals)
			finish(meal, prepareIssue(meal));
		var ingredient = id(command("/ingredients",
				Map.of("name", event, "standardUnit", "kg", "currentPrice", 20000, "active", true)));
		command("/ingredient-purchases", Map.of("enteredAt", now(), "supplierName", event, "lines",
				List.of(Map.of("ingredientId", ingredient, "standardUnit", "kg", "quantity", 10, "unitPrice", 20000))));
		change("/inventory-periods/2027-01/opening-stock",
				Map.of("lines", List.of(Map.of("ingredientId", ingredient, "quantity", 10, "unitPrice", 10000))));
		inventoryCount("2027-01", ingredient);
		var january = command("/inventory-periods/2027-01/closure", null);
		assertThat(january.get("dishRevenue").decimalValue()).isEqualByComparingTo("200000");
		assertThat(january.get("consumptionCost").decimalValue()).isEqualByComparingTo("225000");
		inventoryCount("2027-02", ingredient);
		command("/inventory-periods/2027-02/closure", null);
		command("/inventory-periods/2027-02/reopening", Map.of("reason", "E5 kiểm tra"));
		command("/inventory-periods/2027-01/reopening", Map.of("reason", "E5 sửa nguồn"));
		var report = read("/reports/food-cost?fromMonth=2027-01&toMonth=2027-02");
		assertThat(report.get("totalElements").asLong()).isEqualTo(2);
		for (var row : report.get("items"))
			assertThat(row.get("actualFoodCost").isNull()).isTrue();
		assertThat(jdbc.queryForObject("""
				select count(*) from inventory_period_events
				where actor_id = ? and closing_snapshot is not null
				""", Long.class, managerId)).isEqualTo(2);
	}


	private void inventoryCount(String month, UUID ingredient) throws Exception {
		var lines = new ArrayList<Map<String, Object>>();
		for (int page = 0;; page++) {
			var result = read("/inventory-periods/" + month + "/lines?size=100&page=" + page);
			for (var line : result.get("items")) {
				var id = UUID.fromString(line.get("ingredientId").asText());
				lines.add(Map.of("ingredientId", id, "actualClosingQuantity", id.equals(ingredient) ? 5 : 0));
			}
			if (!result.get("hasNext").asBoolean())
				break;
		}
		change("/inventory-periods/" + month + "/count", Map.of("submit", true, "lines", lines));
	}
}
