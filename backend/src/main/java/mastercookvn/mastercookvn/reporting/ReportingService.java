package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

@Service
@Lazy
@Profile("!api-review")
public class ReportingService implements ReportingOperations {
	private final MealReviews reviews;

	private final DashboardReporting dashboard;

	private final ReportQueries reports;

	public ReportingService(@Lazy MealReviews reviews, @Lazy DashboardReporting dashboard,
			@Lazy ReportQueries reports) {
		this.reviews = reviews;
		this.dashboard = dashboard;
		this.reports = reports;
	}


	@Transactional
	public DashboardView dashboard(LocalDate from, LocalDate to) {
		return dashboard.counts(from, to);
	}


	@Transactional
	public PageResponse<DashboardItem> dashboardItems(DashboardBlock block, LocalDate from, LocalDate to,
			PageQuery page) {
		return dashboard.items(block, from, to, page);
	}


	@Transactional(readOnly = true)
	public RevenueReportView revenue(RevenueFilter filter, PageQuery page) {
		return reports.revenue(filter, page);
	}


	@Transactional(readOnly = true)
	public PageResponse<FoodCostRow> foodCost(String fromMonth, String toMonth, PageQuery page) {
		return reports.foodCost(fromMonth, toMonth, page);
	}


	@Transactional(readOnly = true)
	public BookingStatisticsView bookingStatistics(LocalDate from, LocalDate to, String eventType) {
		return reports.bookings(from, to, eventType);
	}


	@Transactional(readOnly = true)
	public PageResponse<EquipmentReportRow> equipment(EquipmentReportFilter filter, PageQuery page) {
		return reports.equipment(filter, page);
	}


	@Transactional
	public ReviewView review(UUID mealId, UUID idempotencyKey, ReviewInput request) {
		return reviews.record(mealId, idempotencyKey, request);
	}


	@Transactional
	public ReviewView reviewDetail(UUID mealId) {
		return reviews.detail(mealId);
	}


	@Transactional
	public PageResponse<ReviewView> reviews(ReviewFilter filter, PageQuery page) {
		return reviews.list(filter, page);
	}
}
