package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.catalog.seed.FoodCostSeed.*;
import org.springframework.jdbc.core.JdbcTemplate;
import static mastercookvn.mastercookvn.catalog.seed.CatalogSeedIds.id;

final class FoodCostSeedCollisions {
	private final JdbcTemplate jdbc;

	FoodCostSeedCollisions(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	void assertNoCollisions(FoodCostSeed seed, ValidatedCatalogSeed catalog, boolean catalogMissing) {
		if (catalogMissing) {
			assertNoPreexistingActiveIngredients();
		} else {
			assertCatalogForFoodCost(seed, catalog);
		}
		assertFoodCostUserDataFree(seed);
	}


	private void assertNoPreexistingActiveIngredients() {
		var active = jdbc.queryForObject("SELECT count(*) FROM ingredients WHERE active", Integer.class);
		if (active == null || active != 0) {
			throw foodCostConflict();
		}
	}


	private void assertCatalogForFoodCost(FoodCostSeed seed, ValidatedCatalogSeed catalog) {
		var rows = jdbc.query("SELECT id, name, standard_unit, current_price, active FROM ingredients",
				(row, index) -> new IngredientRow(row.getObject("id", UUID.class), row.getString("name"),
						row.getString("standard_unit"), row.getBigDecimal("current_price"), row.getBoolean("active")));
		Map<UUID, IngredientRow> byId = rows.stream().collect(Collectors.toMap(IngredientRow::id, value -> value));
		assertCatalogIngredients(rows, byId, catalog);
		assertProposalPrices(byId, seed.proposal());
		assertMealDishes(seed);
	}


	private void assertCatalogIngredients(List<IngredientRow> rows, Map<UUID, IngredientRow> byId,
			ValidatedCatalogSeed catalog) {
		Set<UUID> activeIds = rows.stream().filter(IngredientRow::active).map(IngredientRow::id)
				.collect(Collectors.toSet());
		Set<UUID> expectedActive = catalog.ingredients().stream().filter(value -> value.active())
				.map(value -> id("ingredient", value.key())).collect(Collectors.toSet());
		if (!activeIds.equals(expectedActive)) {
			throw foodCostConflict();
		}
		for (var ingredient : catalog.ingredients()) {
			var row = byId.get(id("ingredient", ingredient.key()));
			if (row == null || !ingredient.name().equals(row.name()) || !ingredient.standardUnit().equals(row.unit())
					|| ingredient.active() != row.active()) {
				throw foodCostConflict();
			}
		}
	}


	private void assertProposalPrices(Map<UUID, IngredientRow> byId, Proposal proposal) {
		for (var line : proposal.lines()) {
			var row = byId.get(line.ingredientId());
			if (row == null || row.currentPrice().compareTo(line.previousPrice()) != 0) {
				throw foodCostConflict();
			}
		}
	}


	private void assertMealDishes(FoodCostSeed seed) {
		for (var order : seed.orders()) {
			for (var meal : order.meals()) {
				for (var dish : meal.dishes()) {
					var count = jdbc.queryForObject("SELECT count(*) FROM dishes WHERE id = ?", Integer.class,
							dish.dishId());
					if (count == null || count != 1) {
						throw foodCostConflict();
					}
				}
			}
		}
	}


	private void assertFoodCostUserDataFree(FoodCostSeed seed) {
		var customer = seed.customer();
		if (count("SELECT count(*) FROM customers WHERE id = ? OR phone = ?", customer.id(), customer.phone()) > 0) {
			throw foodCostConflict();
		}
		if (count("SELECT count(*) FROM inventory_periods") > 0) {
			throw foodCostConflict();
		}
		assertFoodCostOrdersAndMealsFree(seed);
		assertFoodCostPurchasesFree(seed);
		if (count("SELECT count(*) FROM business_settings") > 0
				|| count("SELECT count(*) FROM target_food_cost_acceptances") > 0) {
			throw foodCostConflict();
		}
		assertFoodCostProposalFree(seed.proposal());
	}


	private void assertFoodCostOrdersAndMealsFree(FoodCostSeed seed) {
		OffsetDateTime from = BusinessClock.startOf(seed.periods().getFirst().month());
		OffsetDateTime to = BusinessClock.startOf(seed.periods().getLast().month().plusMonths(1));
		if (count("SELECT count(*) FROM meals WHERE starts_at >= ? AND starts_at < ?", from, to) > 0) {
			throw foodCostConflict();
		}
		for (var order : seed.orders()) {
			if (count("SELECT count(*) FROM orders WHERE id = ? OR code = ?", order.id(), order.code()) > 0) {
				throw foodCostConflict();
			}
			for (var meal : order.meals()) {
				if (count("SELECT count(*) FROM meals WHERE id = ?", meal.id()) > 0) {
					throw foodCostConflict();
				}
			}
		}
	}


	private void assertFoodCostPurchasesFree(FoodCostSeed seed) {
		OffsetDateTime from = BusinessClock.startOf(seed.periods().getFirst().month());
		OffsetDateTime to = BusinessClock.startOf(seed.periods().getLast().month().plusMonths(1));
		if (count("SELECT count(*) FROM ingredient_purchases WHERE entered_at >= ? AND entered_at < ?", from, to) > 0) {
			throw foodCostConflict();
		}
		for (var purchase : seed.purchases()) {
			if (count("""
					SELECT count(*) FROM ingredient_purchases WHERE id = ? OR code = ? OR idempotency_key = ?
					""", purchase.id(), purchase.code(), purchase.idempotencyKey()) > 0) {
				throw foodCostConflict();
			}
		}
	}


	private void assertFoodCostProposalFree(Proposal proposal) {
		if (count("SELECT count(*) FROM price_proposal_batches WHERE id = ? OR month = ?", proposal.id(),
				proposal.month().atDay(1)) > 0) {
			throw foodCostConflict();
		}
		for (var line : proposal.lines()) {
			int count = line.decisionKey() == null
					? count("SELECT count(*) FROM price_proposal_lines WHERE id = ?", line.id())
					: count("""
							SELECT count(*) FROM price_proposal_lines WHERE id = ? OR decision_idempotency_key = ?
							""", line.id(), line.decisionKey());
			if (count > 0) {
				throw foodCostConflict();
			}
		}
	}


	private int count(String sql, Object... args) {
		var result = jdbc.queryForObject(sql, Integer.class, args);
		return result == null ? 0 : result;
	}


	private static CatalogSeedConflictException foodCostConflict() {
		return new CatalogSeedConflictException(CatalogSeedConflictException.Reason.EXISTING_FOOD_COST_CONFLICT);
	}


	private record IngredientRow(UUID id, String name, String unit, BigDecimal currentPrice, boolean active) {
	}
}
