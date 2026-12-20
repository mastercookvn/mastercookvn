package mastercookvn.mastercookvn.contracts;

import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.booking.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumChanges {
	private final EntityManager entities;

	private final ContractWorkflowRecords records;

	private final BookingMealViews views;

	private final JdbcTemplate jdbc;

	public AddendumChanges(EntityManager entities, ContractWorkflowRecords records, BookingMealViews views,
			JdbcTemplate jdbc) {
		this.entities = entities;
		this.records = records;
		this.views = views;
		this.jdbc = jdbc;
	}


	public Contract lock(UUID contract) {
		return records.lock(contract);
	}


	public Meal meal(UUID id) {
		return entities.find(Meal.class, id);
	}


	public ContractDtos.AddendumMealContent current(Meal meal) {
		var view = views.views(List.of(meal), true).getFirst();
		return new ContractDtos.AddendumMealContent(view.servingTables(), view.dishes(), view.price());
	}


	public void apply(Contract contract, ContractDtos.AddendumView value) {
		var meal = meal(value.mealId());
		meal.setServingTables(value.after().servingTables());
		meal.setSetupTables(Math.min(meal.getSetupTables(), value.after().servingTables()));
		jdbc.update("delete from meal_dishes where meal_id = ?", meal.getId());
		for (var dish : value.after().dishes()) {
			jdbc.update("""
					insert into meal_dishes(id,meal_id,dish_id,dish_name_snapshot,standard_unit_price_snapshot)
					values (?,?,?,?,?)
					""", UUID.randomUUID(), meal.getId(), dish.dishId(), dish.dishNameSnapshot(),
					dish.standardUnitPriceSnapshot());
		}
		var price = entities.createQuery("select p from MealPrice p where p.meal.id = :meal", MealPrice.class)
				.setParameter("meal", meal.getId()).getSingleResult();
		var after = value.after().price();
		price.setDishAmount(after.dishAmount());
		price.setServiceAmount(after.serviceAmount());
		price.setDeliveryFee(after.deliveryFee());
		price.setSurcharge(after.surcharge());
		price.setSurchargeReason(after.surchargeReason());
		price.setTaxAmount(after.taxAmount());
		price.setRoundingDifference(after.roundingDifference());
		price.setTotal(after.total());
		contract.setTotalValue(contract.getTotalValue().add(value.difference()));
		contract.setRequiredDeposit(contract.getRequiredDeposit().add(value.extraDeposit()));
		entities.flush();
	}
}
