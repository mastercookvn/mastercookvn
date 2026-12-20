package mastercookvn.mastercookvn.equipment;

import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.contracts.SettlementReconciliation;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentIssueStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class EquipmentCountCompletion {
	private final EquipmentStock stock;

	private final EquipmentActors actors;

	private final SettlementReconciliation settlements;

	private final EntityManager entities;

	public EquipmentCountCompletion(EquipmentStock stock, EquipmentActors actors, SettlementReconciliation settlements,
			EntityManager entities) {
		this.stock = stock;
		this.actors = actors;
		this.settlements = settlements;
		this.entities = entities;
	}


	public void confirm(EquipmentIssue issue, EquipmentCountDetails.CountAssessment assessment) {
		stock.receive(assessment);
		issue.setStatus(EquipmentIssueStatus.COUNTED);
		var meal = issue.getMeal();
		if (meal.getStatus() == MealStatus.AWAITING_COUNT) {
			meal.setStatus(MealStatus.AWAITING_SETTLEMENT);
			meal.setStatusUpdatedBy(actors.current());
			meal.setStatusUpdatedAt(actors.now());
		}
		stock.markIssued(meal.getId(), false);
		entities.createQuery("select c.id from Contract c where c.order.id = :order", java.util.UUID.class)
				.setParameter("order", meal.getOrder().getId()).getResultStream().forEach(settlements::contract);
	}
}
