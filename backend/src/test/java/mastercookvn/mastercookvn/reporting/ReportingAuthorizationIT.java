package mastercookvn.mastercookvn.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class ReportingAuthorizationIT extends ContractWorkflowFixture {
	@Autowired
	ReportingService reports;

	private static final LocalDate FROM = LocalDate.of(2027, 1, 1);

	private static final LocalDate TO = LocalDate.of(2027, 1, 31);

	@Test
	void eachRoleSeesOnlyItsCountsAndCanReadOnlyItsItems() {
		role("HR_MANAGER");
		assertThat(blocks()).containsExactly(DashboardBlock.MEALS_BELOW_SUGGESTED_STAFFING);
		assertThat(reports.dashboardItems(DashboardBlock.MEALS_BELOW_SUGGESTED_STAFFING, FROM, TO,
				new PageQuery(0, 20, null))).isNotNull();
		assertThatThrownBy(
				() -> reports.dashboardItems(DashboardBlock.REFUNDS_DUE, FROM, TO, new PageQuery(0, 20, null)))
				.isInstanceOf(AccessDeniedException.class);
		role("ACCOUNTANT");
		assertThat(blocks()).containsExactlyInAnyOrder(DashboardBlock.CONTRACTS_AWAITING_DEPOSIT,
				DashboardBlock.MEALS_AWAITING_SETTLEMENT, DashboardBlock.REFUNDS_DUE,
				DashboardBlock.INVENTORY_AWAITING_CLOSE);
		role("STOREKEEPER");
		assertThat(blocks()).containsExactlyInAnyOrder(DashboardBlock.MEALS_AWAITING_ISSUE,
				DashboardBlock.MEALS_AWAITING_COUNT, DashboardBlock.EQUIPMENT_BELOW_MINIMUM);
		role("BRANCH_MANAGER");
		assertThat(blocks()).containsExactlyInAnyOrder(DashboardBlock.values());
	}


	@Test
	void multipleRolesUseADistinctUnionRatherThanAllBlocks() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ACTOR, null,
				List.of(new SimpleGrantedAuthority("ROLE_ACCOUNTANT"), new SimpleGrantedAuthority("ROLE_CONSULTANT"))));
		var blocks = blocks();
		assertThat(blocks).hasSize(9);
		assertThat(blocks).doesNotContain(DashboardBlock.UNPROCESSED_PRICE_PROPOSALS,
				DashboardBlock.EQUIPMENT_BELOW_MINIMUM, DashboardBlock.MEALS_BELOW_SUGGESTED_STAFFING);
	}


	@Test
	void everyManagerBlockUsesTheSameFilteredCountAsItsItemPage() {
		role("BRANCH_MANAGER");
		for (var value : reports.dashboard(FROM, TO).counts()) {
			var page = reports.dashboardItems(value.block(), FROM, TO, new PageQuery(0, 1, null));
			assertThat(page.totalElements()).as(value.block().name()).isEqualTo(value.count());
			assertThat(page.items()).hasSizeLessThanOrEqualTo(1);
		}
		role("CUSTOMER");
		assertThatThrownBy(() -> reports.dashboard(FROM, TO)).isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> reports.revenue(new RevenueFilter(FROM, TO, ReportGrouping.DAY, null),
				new PageQuery(0, 20, null))).isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(
				() -> reports.equipment(new EquipmentReportFilter(FROM, TO, null, null), new PageQuery(0, 20, null)))
				.isInstanceOf(AccessDeniedException.class);
	}


	private Set<DashboardBlock> blocks() {
		return reports.dashboard(FROM, TO).counts().stream().map(ReportingDtos.DashboardCount::block)
				.collect(Collectors.toSet());
	}


	@Test
	void depositBlockIncludesContractsWhoseTotalIsPaidButOneMealIsUnfunded() {
		role("ACCOUNTANT");
		payments.manual(issued.id(), java.util.UUID.randomUUID(),
				new mastercookvn.mastercookvn.payments.PaymentDtos.ManualPaymentInput(
						new java.math.BigDecimal("100000"), ManualPaymentMethod.CASH, NOW, "DASHBOARD-MEAL-DEPOSIT",
						null, List.of(new mastercookvn.mastercookvn.payments.PaymentDtos.AllocationInput(
								issued.issuedMeals().getFirst().mealId(), new java.math.BigDecimal("100000")))));
		assertThat(
				reports.dashboardItems(DashboardBlock.CONTRACTS_AWAITING_DEPOSIT, FROM, TO, new PageQuery(0, 20, null))
						.items())
				.extracting(DashboardItem::contractId).contains(issued.id());
	}
}
