package mastercookvn.mastercookvn.reporting;

import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.reporting.ReportingDtos.*;

import java.time.LocalDate;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ReportQueries {
	private final RevenueReporting revenue;

	private final PeriodReporting periods;

	private final EquipmentReporting equipment;

	public ReportQueries(RevenueReporting revenue, PeriodReporting periods, EquipmentReporting equipment) {
		this.revenue = revenue;
		this.periods = periods;
		this.equipment = equipment;
	}


	public RevenueReportView revenue(RevenueFilter filter, PageQuery page) {
		return revenue.report(filter, page);
	}


	public PageResponse<FoodCostRow> foodCost(String from, String to, PageQuery page) {
		return periods.foodCost(from, to, page);
	}


	public BookingStatisticsView bookings(LocalDate from, LocalDate to, String eventType) {
		return periods.bookings(from, to, eventType);
	}


	public PageResponse<EquipmentReportRow> equipment(EquipmentReportFilter filter, PageQuery page) {
		return equipment.report(filter, page);
	}
}
