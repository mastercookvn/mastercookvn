package mastercookvn.mastercookvn.settings;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import mastercookvn.mastercookvn.application.ApplicationException;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import mastercookvn.mastercookvn.inventory.InventoryPeriod;
import mastercookvn.mastercookvn.persistence.DomainTypes.InventoryPeriodStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class FoodCostAcceptances {
	private final SettingsHistory history;

	private final EntityManager entities;

	private final FoodCostAcceptanceRecords records;

	private final SettingsActor actor;

	public FoodCostAcceptances(SettingsHistory history, EntityManager entities, FoodCostAcceptanceRecords records,
			SettingsActor actor) {
		this.history = history;
		this.entities = entities;
		this.records = records;
		this.actor = actor;
	}


	public SettingsDtos.TargetFoodCostAcceptanceView accept(String source, UUID key) {
		if (key == null) {
			throw new ApplicationException(Kind.INVALID_INPUT, "INVALID_FOOD_COST_ACCEPTANCE",
					"Yêu cầu chưa đủ thông tin. Vui lòng tải lại trang và thử lại.");
		}
		var month = month(source);
		actor.lockWrites();
		var previous = records.replay(actor.current().getId(), key, month);
		if (previous.isPresent()) {
			return previous.get();
		}
		var period = entities
				.createQuery("select p from InventoryPeriod p where p.month = :month", InventoryPeriod.class)
				.setParameter("month", month).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultStream().findFirst()
				.orElseThrow(() -> new ApplicationException(Kind.NOT_FOUND, "FOOD_COST_SOURCE_NOT_FOUND",
						"Không tìm thấy kỳ nguồn."));
		entities.refresh(period);
		if (period.getStatus() != InventoryPeriodStatus.CLOSED || period.getActualFoodCost() == null
				|| period.getActualFoodCost().signum() <= 0 || period.getCloseIdempotencyKey() == null) {
			throw new ApplicationException(Kind.CONFLICT, "FOOD_COST_SOURCE_UNAVAILABLE",
					"Chỉ chấp nhận food cost dương của kỳ đã chốt.");
		}
		var input = history.current().values().toBuilder().targetFoodCost(period.getActualFoodCost()).build();
		return records.save(period, history.append(input), key);
	}


	public SettingsDtos.TargetFoodCostAcceptanceView read(UUID id) {
		return records.read(id);
	}


	private static YearMonth month(String value) {
		if (value == null) {
			throw new ApplicationException(Kind.INVALID_INPUT, "INVALID_FOOD_COST_MONTH", "Cần kỳ nguồn dạng YYYY-MM.");
		}
		try {
			return YearMonth.parse(value);
		} catch (DateTimeParseException failure) {
			throw new ApplicationException(Kind.INVALID_INPUT, "INVALID_FOOD_COST_MONTH",
					"Kỳ nguồn phải có dạng YYYY-MM.");
		}
	}
}
