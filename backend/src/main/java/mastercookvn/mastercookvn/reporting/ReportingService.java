package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

@Service
@Lazy
@Profile("!api-review")
public class ReportingService implements ReportingOperations {
	private final MealReviews reviews;

	public ReportingService(@Lazy MealReviews reviews) {
		this.reviews = reviews;
	}


	public DashboardView dashboard(LocalDate from, LocalDate to) {
		throw new NotImplementedException();
	}


	public PageResponse<DashboardItem> dashboardItems(DashboardBlock block, LocalDate from, LocalDate to,
			PageQuery page) {
		throw new NotImplementedException();
	}


	public RevenueReportView revenue(RevenueFilter filter, PageQuery page) {
		throw new NotImplementedException();
	}


	public PageResponse<FoodCostRow> foodCost(String fromMonth, String toMonth, PageQuery page) {
		throw new NotImplementedException();
	}


	public BookingStatisticsView bookingStatistics(LocalDate from, LocalDate to, String eventType) {
		throw new NotImplementedException();
	}


	public PageResponse<EquipmentReportRow> equipment(EquipmentReportFilter filter, PageQuery page) {
		throw new NotImplementedException();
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
