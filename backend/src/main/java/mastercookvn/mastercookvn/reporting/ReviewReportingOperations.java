package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.reporting.ReportingDtos.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("api-review")
public class ReviewReportingOperations implements ReportingOperations {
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


	public ReviewView review(UUID mealId, UUID key, ReviewInput input) {
		throw new NotImplementedException();
	}


	public ReviewView reviewDetail(UUID mealId) {
		throw new NotImplementedException();
	}


	public PageResponse<ReviewView> reviews(ReviewFilter filter, PageQuery page) {
		throw new NotImplementedException();
	}
}
