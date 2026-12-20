package mastercookvn.mastercookvn.contracts;

import java.util.Set;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumCapacity {
	private final ResourceCapacityEvaluation evaluation;

	private final ResourceCapacityRecords records;

	private final JdbcTemplate jdbc;

	public AddendumCapacity(ResourceCapacityEvaluation evaluation, ResourceCapacityRecords records, JdbcTemplate jdbc) {
		this.evaluation = evaluation;
		this.records = records;
		this.jdbc = jdbc;
	}


	public void replace(Contract contract, UUID mealId) {
		var meals = records.lockOrder(contract.getOrder().getId());
		var target = meals.stream().filter(item -> item.getId().equals(mealId)).findFirst().orElseThrow();
		var capacity = evaluation.evaluate(contract.getOrder().getId(), meals, java.util.Map.of(mealId,
				new ResourceCapacityEvaluation.Proposed(target.getServingTables(), target.getSetupTables())));
		if (!capacity.sufficient()) {
			throw new BookingConflictException("Không đủ tài nguyên để áp dụng phụ lục.");
		}
		var meal = meals.stream().filter(item -> item.getId().equals(mealId)).findFirst().orElseThrow();
		var view = capacity.meals().stream().filter(item -> item.mealId().equals(mealId)).findFirst().orElseThrow();
		jdbc.update("delete from equipment_reservations where meal_id = ? and not issued", mealId);
		for (var equipment : view.equipment()) {
			if (equipment.required() > 0) {
				jdbc.update(
						"""
								insert into equipment_reservations(id,meal_id,equipment_type_id,quantity,starts_at,ends_at,status,issued)
								values (?,?,?,?,?,?,'CONFIRMED',false)
								""",
						UUID.randomUUID(), mealId, equipment.equipmentTypeId(), equipment.required(),
						meal.getEquipmentStartsAt(), meal.getEquipmentEndsAt());
			}
		}
	}


	public void check(Contract contract, UUID mealId, ContractDtos.AddendumMealContent proposed) {
		if (!available(contract, mealId, proposed)) {
			throw new BookingConflictException("Không đủ tài nguyên để áp dụng phụ lục.");
		}
	}


	public boolean available(Contract contract, UUID mealId, ContractDtos.AddendumMealContent proposed) {
		var meals = records.lockOrder(contract.getOrder().getId());
		var meal = meals.stream().filter(item -> item.getId().equals(mealId)).findFirst().orElseThrow();
		var capacity = evaluation.evaluate(contract.getOrder().getId(), meals,
				java.util.Map.of(mealId, new ResourceCapacityEvaluation.Proposed(proposed.servingTables(),
						Math.min(meal.getSetupTables(), proposed.servingTables()))));
		return capacity.sufficient();
	}
}
