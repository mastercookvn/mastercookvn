package mastercookvn.mastercookvn.reporting;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import mastercookvn.mastercookvn.application.NotImplementedException;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

@Service
public class ReportingService {
	public DashboardView dashboard(LocalDate from, LocalDate to) {
		throw new NotImplementedException();
	}


	public PageResponse<DashboardItem> dashboardItems(DashboardBlock block, LocalDate from, LocalDate to,
			PageQuery page) {
		throw new NotImplementedException();
	}


	public RevenueReportView revenue(LocalDate from, LocalDate to, ReportGrouping groupBy, String eventType,
			PageQuery page) {
		throw new NotImplementedException();
	}


	public PageResponse<FoodCostRow> foodCost(String fromMonth, String toMonth, PageQuery page) {
		throw new NotImplementedException();
	}


	public BookingStatisticsView bookingStatistics(LocalDate from, LocalDate to, String eventType) {
		throw new NotImplementedException();
	}


	public PageResponse<EquipmentReportRow> equipment(LocalDate from, LocalDate to, UUID equipmentTypeId,
			Boolean belowMinimum, PageQuery page) {
		throw new NotImplementedException();
	}


	public ReviewView review(UUID mealId, UUID idempotencyKey, ReviewInput request) {
		throw new NotImplementedException();
	}


	public ReviewView reviewDetail(UUID mealId) {
		throw new NotImplementedException();
	}


	public PageResponse<ReviewView> reviews(LocalDate from, LocalDate to, Integer rating, String eventType,
			PageQuery page) {
		throw new NotImplementedException();
	}
}
