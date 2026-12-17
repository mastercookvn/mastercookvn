package mastercookvn.mastercookvn.settings;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class OperationalPolicy {
	@Column(name = "staff_arrival_before_hours")
	private int staffArrivalBeforeHours;

	@Column(name = "equipment_cleaning_buffer_hours")
	private int equipmentCleaningBufferHours;

	@Column(name = "maximum_working_hours_per_day")
	private int maximumWorkingHoursPerDay;

	@Column(name = "minimum_rest_hours_between_shifts")
	private int minimumRestHoursBetweenShifts;

	@Column(name = "setup_tables_per_server")
	private int setupTablesPerServer;

	@Column(name = "serving_tables_per_cook")
	private int servingTablesPerCook;

	@Column(name = "minimum_cooks")
	private int minimumCooks;

	@Column(name = "drivers_per_ten_tables")
	private int driversPerTenTables;
}
