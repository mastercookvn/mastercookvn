package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.inventory.InventoryPeriod;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class FoodCostAcceptanceRecords {
	private final JdbcTemplate jdbc;

	public FoodCostAcceptanceRecords(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public Optional<TargetFoodCostAcceptanceView> replay(UUID actor, UUID key, YearMonth month) {
		var ids = jdbc.queryForList("""
				select id from target_food_cost_acceptances where accepted_by_id = ? and request_key = ?
				""", UUID.class, actor, key);
		if (ids.isEmpty()) {
			return Optional.empty();
		}
		var result = read(ids.getFirst());
		if (!result.sourceMonth().equals(month)) {
			throw new ApplicationException(Kind.CONFLICT, "FOOD_COST_ACCEPTANCE_REPLAY_CONFLICT",
					"Khóa yêu cầu đã dùng cho kỳ khác.");
		}
		return Optional.of(result);
	}


	public TargetFoodCostAcceptanceView save(InventoryPeriod period, BusinessSettings settings, UUID key) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into target_food_cost_acceptances
				(id,source_period_id,source_month,source_close_key,target_food_cost,settings_id,
				effective_at,accepted_by_id,request_key)
				values (?,?,?,?,?,?,?,?,?)
				""", id, period.getId(), period.getMonth().atDay(1), period.getCloseIdempotencyKey(),
				period.getActualFoodCost(), settings.getId(), settings.getEffectiveAt(),
				settings.getUpdatedBy().getId(), key);
		return read(id);
	}


	public TargetFoodCostAcceptanceView read(UUID id) {
		return jdbc
				.query("""
						select a.*, (p.status is distinct from 'CLOSED' or p.close_idempotency_key is distinct from a.source_close_key)
						as source_outdated from target_food_cost_acceptances a
						join inventory_periods p on p.id = a.source_period_id where a.id = ?
						""",
						(row, index) -> TargetFoodCostAcceptanceView.builder().id(id)
								.sourceMonth(YearMonth.from(row.getDate("source_month").toLocalDate()))
								.targetFoodCost(row.getBigDecimal("target_food_cost"))
								.effectiveAt(row.getObject("effective_at", OffsetDateTime.class))
								.acceptedById(row.getObject("accepted_by_id", UUID.class))
								.sourceCloseKey(row.getObject("source_close_key", UUID.class))
								.sourceOutdated(row.getBoolean("source_outdated")).build(),
						id)
				.stream().findFirst().orElseThrow(() -> new ApplicationException(Kind.NOT_FOUND,
						"FOOD_COST_ACCEPTANCE_NOT_FOUND", "Không tìm thấy lần chấp nhận mục tiêu food cost."));
	}
}
