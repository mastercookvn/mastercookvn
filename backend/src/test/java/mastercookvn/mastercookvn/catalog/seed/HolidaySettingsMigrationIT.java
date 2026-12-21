package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class HolidaySettingsMigrationIT {
	@Test
	void legacySettingsReceiveHolidayDefaultsWithoutChangingExistingValues() throws Exception {
		try (var db = new CatalogSeedTestDatabase()) {
			db.migrate("13");
			var actor = UUID.randomUUID();
			var settings = UUID.randomUUID();
			db.jdbc.update("""
					insert into accounts (id, phone, password_hash, display_name, status)
					values (?, '0900900403', 'unused', 'Quản lý cũ', 'ACTIVE')
					""", actor);
			db.jdbc.update("""
					insert into business_settings (
						id, target_food_cost, tax_rate, recommended_dish_count, minimum_deposit_rate,
						maximum_deposit_rate, default_equipment_reserve_rate, quotation_validity_days,
						temporary_hold_hours, qr_validity_minutes, minimum_advance_booking_days,
						maximum_advance_booking_days, minimum_serving_tables, dish_change_deadline_days,
						table_change_deadline_days, maximum_table_reduction_rate, free_delivery_radius_km,
						delivery_fee_per_km, reference_radius_km, staff_arrival_before_hours,
						equipment_cleaning_buffer_hours, maximum_working_hours_per_day,
						minimum_rest_hours_between_shifts, setup_tables_per_server, serving_tables_per_cook,
						minimum_cooks, drivers_per_ten_tables, compensation_exempt_loss_rate,
						money_rounding_unit, maximum_failed_login_attempts, effective_at, updated_by_id)
					values (?, 0.42, 0.08, 7, 0.6, 0.9, 0.12, 8, 25, 16, 4, 91, 2, 6, 4, 0.16,
						11, 16000, 21, 4, 13, 13, 9, 4, 6, 3, 3, 0.02, 1000, 6, now(), ?)
					""", settings, actor);
			db.jdbc.update("insert into deposit_refund_tiers values (?, 0, 0), (?, 20, 0.6)", settings, settings);
			var before = db.jdbc.queryForMap("select * from business_settings where id = ?", settings);
			db.migrate(null);
			var after = db.jdbc.queryForMap("select * from business_settings where id = ?", settings);
			assertThat(after.remove("holiday_surcharge_rate")).isEqualTo(new BigDecimal("0.10000000"));
			assertThat(after.remove("tet_surcharge_rate")).isEqualTo(new BigDecimal("0.20000000"));
			assertThat(after.remove("revision")).isEqualTo(1L);
			assertThat(after).isEqualTo(before);
			assertThat(db.count("deposit_refund_tiers")).isEqualTo(2);
			for (String column : java.util.List.of("holiday_surcharge_rate", "tet_surcharge_rate")) {
				assertThatThrownBy(() -> db.jdbc.update("update business_settings set " + column + " = -0.01"))
						.isInstanceOf(DataIntegrityViolationException.class);
				assertThatThrownBy(() -> db.jdbc.update("update business_settings set " + column + " = null"))
						.isInstanceOf(DataIntegrityViolationException.class);
			}
		}
	}
}
