package mastercookvn.mastercookvn.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import mastercookvn.mastercookvn.inventory.InventoryPeriod;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import mastercookvn.mastercookvn.staffing.StaffingDtos.ProgressInput;
import mastercookvn.mastercookvn.staffing.StaffingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReportingServiceIT extends ContractWorkflowFixture {
	@Autowired
	ReportingService reports;

	@Autowired
	StaffingService staffing;

	@BeforeEach
	void serveAndCancel() {
		role("CUSTOMER");
		contracts.confirm(issued.id(), new OnlineConfirmation(true, issued.contentVersion()));
		role("ACCOUNTANT");
		payments.manual(issued.id(), UUID.randomUUID(), deposit("REPORT-RECEIPT"));
		role("CONSULTANT");
		for (var action : MealProgress.values()) {
			staffing.progress(issued.issuedMeals().getFirst().mealId(), UUID.randomUUID(), new ProgressInput(action));
		}
		role("CUSTOMER");
		var request = contracts.requestCancellation(issued.orderId(), UUID.randomUUID(),
				new CancellationInput(List.of(issued.issuedMeals().getLast().mealId()), "Hủy bữa"));
		contracts.confirmCancellation(request.id(), UUID.randomUUID());
		role("ACCOUNTANT");
	}


	@Test
	void serviceRevenueNotCashReceipts() {
		var service = reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 1, 12), ReportGrouping.DAY, "Tiệc"),
				new PageQuery(0, 20, null));
		assertThat(service.totals().dishRevenue()).isEqualByComparingTo("100000");
		assertThat(service.totals().payments()).isZero();
		var payment = reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 2), ReportGrouping.DAY, "Tiệc"),
				new PageQuery(0, 20, null));
		assertThat(payment.totals().dishRevenue()).isZero();
		assertThat(payment.totals().payments()).isEqualByComparingTo("100000");
	}


	@Test
	void retainedCancellationMoneyNotDishRevenue() {
		var report = reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), ReportGrouping.MONTH, "Tiệc"),
				new PageQuery(0, 20, null));
		assertThat(report.totals().dishRevenue()).isEqualByComparingTo("100000");
		assertThat(report.totals().retainedCancellationMoney()).isEqualByComparingTo("50000");
	}


	@Test
	void joinsDoNotMultiplyAllocations() {
		var report = reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), ReportGrouping.DAY, "Tiệc"),
				new PageQuery(0, 1, null));
		assertThat(report.totals().payments()).isEqualByComparingTo("100000");
		assertThat(report.totals().dishRevenue()).isEqualByComparingTo("100000");
		assertThat(report.rows().totalElements()).isGreaterThan(1);
		assertThat(report.rows().items()).hasSize(1);
	}


	@Test
	void monthlyFoodCostOnlyForClosedPeriods() {
		var period = new InventoryPeriod();
		period.setMonth(YearMonth.of(2099, 1));
		period.setStatus(null);
		entities.persist(period);
		entities.flush();
		var page = reports.foodCost("2099-01", "2099-01", new PageQuery(0, 20, null));
		assertThat(page.items()).hasSize(1);
		assertThat(page.items().getFirst().actualFoodCost()).isNull();
		assertThat(page.items().getFirst().consumptionCost()).isNull();
	}


	@Test
	void zeroMealsHasUndefinedCancellationRate() {
		var statistics = reports.bookingStatistics(LocalDate.of(2099, 1, 1), LocalDate.of(2099, 1, 31), null);
		assertThat(statistics.mealCount()).isZero();
		assertThat(statistics.mealCancellationRate()).isNull();
		assertThat(statistics.averageRating()).isNull();
	}


	@Test
	void equipmentBalancesReconcileWithActions() {
		role("STOREKEEPER");
		var type = jdbc.queryForObject("select equipment_type_id from meal_manual_equipment where meal_id = ?",
				UUID.class, issued.issuedMeals().getFirst().mealId());
		var row = reports
				.equipment(new EquipmentReportFilter(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), type, null),
						new PageQuery(0, 20, null))
				.items().getFirst();
		assertThat(row.ownedQuantity()).isEqualTo(row.readyQuantity() + row.inUseQuantity() + row.damagedQuantity());
		assertThat(row.ownedQuantity()).isEqualTo(2);
		assertThat(row.purchased()).isZero();
		assertThat(row.compensation()).isEqualByComparingTo(BigDecimal.ZERO);
	}


	@Test
	void failedMoneyDoesNotCountAndVietnamMonthAndEventFiltersStayExact() {
		jdbc.update(
				"""
						insert into payment_transactions(id,contract_id,type,method,amount,status,reference_code,occurred_at,recorded_by_id)
						values (?,?,'PAYMENT','CASH',900000,'FAILED','REPORT-FAILED',?,?)
						""",
				UUID.randomUUID(), issued.id(), NOW, ACTOR);
		jdbc.update("update meals set starts_at = ?, ends_at = ? where id = ?",
				OffsetDateTime.parse("2027-01-31T18:00:00Z"), OffsetDateTime.parse("2027-01-31T21:00:00Z"),
				issued.issuedMeals().getFirst().mealId());
		var february = reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 1), ReportGrouping.MONTH, "Tiệc"),
				new PageQuery(0, 1, null));
		assertThat(february.totals().dishRevenue()).isEqualByComparingTo("100000");
		assertThat(february.rows().items().getFirst().periodStartsOn()).isEqualTo(LocalDate.of(2027, 2, 1));
		assertThat(reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 2), ReportGrouping.DAY, "Tiệc"),
				new PageQuery(0, 20, null)).totals().payments()).isEqualByComparingTo("100000");
		assertThat(reports.revenue(
				new RevenueFilter(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 1), ReportGrouping.MONTH, "tiệc"),
				new PageQuery(0, 20, null)).totals().dishRevenue()).isZero();
	}


	@Test
	void closedFoodCostKeepsTheRecordedRevenueConsumptionAndProfit() {
		var period = new InventoryPeriod();
		period.setMonth(YearMonth.of(2099, 2));
		period.setStatus(InventoryPeriodStatus.CLOSED);
		period.setDishRevenue(new BigDecimal("900000"));
		period.setConsumptionCost(new BigDecimal("225000"));
		period.setActualFoodCost(new BigDecimal("0.25"));
		period.setIngredientProfit(new BigDecimal("675000"));
		period.setClosedBy(entities.getReference(mastercookvn.mastercookvn.accounts.Account.class, ACTOR));
		period.setClosedAt(NOW);
		period.setCountedBy(entities.getReference(mastercookvn.mastercookvn.accounts.Account.class, ACTOR));
		period.setCountedAt(NOW);
		period.setCloseIdempotencyKey(UUID.randomUUID());
		entities.persist(period);
		entities.flush();
		var value = reports.foodCost("2099-02", "2099-02", new PageQuery(0, 20, null)).items().getFirst();
		assertThat(value.dishRevenue()).isEqualByComparingTo("900000");
		assertThat(value.consumptionCost()).isEqualByComparingTo("225000");
		assertThat(value.actualFoodCost()).isEqualByComparingTo("0.25");
		assertThat(value.ingredientProfit()).isEqualByComparingTo("675000");
	}


	@Test
	void bookingStatisticsCountTheOrderOnceAndKeepCancellationSeparate() {
		var value = reports.bookingStatistics(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 1, 12), "Tiệc");
		assertThat(value.mealCount()).isEqualTo(2);
		assertThat(value.cancelledMealCount()).isEqualTo(1);
		assertThat(value.mealCancellationRate()).isEqualByComparingTo("0.5");
		assertThat(value.ordersByStatus().values().stream().mapToLong(Long::longValue).sum()).isEqualTo(1);
	}
}
