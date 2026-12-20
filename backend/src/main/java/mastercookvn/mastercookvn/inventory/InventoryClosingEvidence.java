package mastercookvn.mastercookvn.inventory;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import lombok.Builder;
import mastercookvn.mastercookvn.booking.ResourceCapacityGuard;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class InventoryClosingEvidence {
	private final ResourceCapacityGuard guard;

	private final EntityManager entities;

	private final JsonMapper json;

	public InventoryClosingEvidence(ResourceCapacityGuard guard, EntityManager entities, JsonMapper json) {
		this.guard = guard;
		this.entities = entities;
		this.json = json;
	}


	void lockSources() {
		guard.lock();
	}


	String capture(InventoryPeriod period) {
		entities.flush();
		var lines = entities.createQuery("""
				select l from InventoryLine l where l.period.id = :period order by l.ingredient.id
				""", InventoryLine.class).setParameter("period", period.getId()).getResultStream()
				.map(line -> Stock.builder().ingredientId(line.getIngredient().getId())
						.openingQuantity(line.getOpeningQuantity()).openingValue(line.getOpeningValue())
						.purchasedQuantity(line.getPurchasedQuantity()).purchasedValue(line.getPurchasedValue())
						.actualClosingQuantity(line.getActualClosingQuantity())
						.averageUnitPrice(line.getAverageUnitPrice()).closingValue(line.getClosingValue())
						.consumptionCost(line.getConsumptionCost()).build())
				.toList();
		return json.writeValueAsString(new Snapshot(InventoryLedger.toView(period), lines));
	}

	record Snapshot(InventoryDtos.InventoryPeriodView period, List<Stock> lines) {
	}

	@Builder
	record Stock(UUID ingredientId, BigDecimal openingQuantity, BigDecimal openingValue, BigDecimal purchasedQuantity,
			BigDecimal purchasedValue, BigDecimal actualClosingQuantity, BigDecimal averageUnitPrice,
			BigDecimal closingValue, BigDecimal consumptionCost) {
	}
}
