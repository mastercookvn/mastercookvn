package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.reporting.ReportingDtos.*;

public interface ReportingOperations {
	DashboardView dashboard(LocalDate from, LocalDate to);


	PageResponse<DashboardItem> dashboardItems(DashboardBlock block, LocalDate from, LocalDate to, PageQuery page);


	RevenueReportView revenue(RevenueFilter filter, PageQuery page);


	PageResponse<FoodCostRow> foodCost(String fromMonth, String toMonth, PageQuery page);


	BookingStatisticsView bookingStatistics(LocalDate from, LocalDate to, String eventType);


	PageResponse<EquipmentReportRow> equipment(EquipmentReportFilter filter, PageQuery page);


	ReviewView review(UUID mealId, UUID key, ReviewInput input);


	ReviewView reviewDetail(UUID mealId);


	PageResponse<ReviewView> reviews(ReviewFilter filter, PageQuery page);
}
