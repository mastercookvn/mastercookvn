package mastercookvn.mastercookvn.catalog.seed;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.catalog.seed.FoodCostSeed.*;
import org.springframework.jdbc.core.JdbcTemplate;

final class FoodCostSeedStore {
	private final JdbcTemplate jdbc;

	FoodCostSeedStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	void lock() {
		for (var table : List.of("ingredients", "dishes", "customers", "orders", "meals", "meal_dishes", "meal_prices",
				"ingredient_purchases", "ingredient_purchase_lines", "inventory_periods", "inventory_lines",
				"business_settings", "deposit_refund_tiers", "target_food_cost_acceptances", "price_proposal_batches",
				"price_proposal_lines")) {
			jdbc.execute("LOCK TABLE " + table + " IN SHARE ROW EXCLUSIVE MODE");
		}
	}


	void assertNoCollisions(FoodCostSeed seed, ValidatedCatalogSeed catalog, boolean catalogMissing) {
		new FoodCostSeedCollisions(jdbc).assertNoCollisions(seed, catalog, catalogMissing);
	}


	void insert(FoodCostSeed seed) {
		insertOrdersAndMeals(seed);
		insertPurchases(seed);
		insertPeriods(seed);
		insertSettingsAndAcceptance(seed);
		insertProposal(seed);
	}


	private void insertOrdersAndMeals(FoodCostSeed seed) {
		var customer = seed.customer();
		jdbc.update("""
				INSERT INTO customers (id, version, name, phone, contact_address, notes)
				VALUES (?, 0, ?, ?, ?, ?)
				""", customer.id(), customer.name(), customer.phone(), customer.contactAddress(), customer.notes());
		for (var order : seed.orders()) {
			jdbc.update("""
					INSERT INTO orders (id, version, code, customer_id, created_by_id, channel, status,
					created_at, notes) VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?)
					""", order.id(), order.code(), order.customerId(), order.createdById(), order.channel().name(),
					order.status().name(), order.createdAt(), order.notes());
			for (var meal : order.meals()) {
				jdbc.update("""
						INSERT INTO meals (id, version, order_id, event_type, address, starts_at, ends_at,
						original_serving_tables, serving_tables, setup_tables, setup_chairs, contact_name,
						contact_phone, status, status_updated_by_id, status_updated_at, notes)
						VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
						""", meal.id(), order.id(), meal.eventType(), meal.address(), meal.startsAt(), meal.endsAt(),
						meal.servingTables(), meal.servingTables(), meal.setupTables(), meal.setupChairs(),
						meal.contactName(), meal.contactPhone(), meal.status().name(), meal.statusUpdatedById(),
						meal.statusUpdatedAt(), meal.notes());
				for (var dish : meal.dishes()) {
					jdbc.update("""
							INSERT INTO meal_dishes (id, version, meal_id, dish_id, dish_name_snapshot,
							standard_unit_price_snapshot) VALUES (?, 0, ?, ?, ?, ?)
							""", derivedId("meal-dish", meal.id() + ":" + dish.dishKey()), meal.id(), dish.dishId(),
							dish.dishName(), dish.standardPrice());
				}
				var price = meal.price();
				jdbc.update("""
						INSERT INTO meal_prices (id, version, meal_id, dish_amount, service_amount, delivery_fee,
						surcharge, surcharge_reason, tax_rate, tax_amount, rounding_difference, total)
						VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
						""", derivedId("meal-price", meal.id().toString()), meal.id(), price.dishAmount(),
						price.serviceAmount(), price.deliveryFee(), price.surcharge(), price.surchargeReason(),
						price.taxRate(), price.taxAmount(), price.roundingDifference(), price.total());
			}
		}
	}


	private void insertPurchases(FoodCostSeed seed) {
		for (var purchase : seed.purchases()) {
			jdbc.update("""
					INSERT INTO ingredient_purchases (id, version, code, entered_at, supplier_name, supplier_phone,
					entered_by_id, notes, idempotency_key) VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?)
					""", purchase.id(), purchase.code(), purchase.enteredAt(), purchase.supplierName(),
					purchase.supplierPhone(), purchase.enteredById(), purchase.notes(), purchase.idempotencyKey());
			for (var line : purchase.lines()) {
				jdbc.update("""
						INSERT INTO ingredient_purchase_lines (id, version, receipt_id, ingredient_id,
						unit_snapshot, quantity, unit_price) VALUES (?, 0, ?, ?, ?, ?, ?)
						""", derivedId("purchase-line", purchase.id() + ":" + line.ingredientKey()), purchase.id(),
						line.ingredientId(), line.unitSnapshot(), line.quantity(), line.unitPrice());
			}
		}
	}


	private void insertPeriods(FoodCostSeed seed) {
		for (var period : seed.periods()) {
			jdbc.update("""
					INSERT INTO inventory_periods (id, version, month, status, dish_revenue, consumption_cost,
					actual_food_cost, ingredient_profit, counted_by_id, counted_at, closed_by_id, closed_at,
					close_idempotency_key) VALUES (?, 0, ?, 'CLOSED', ?, ?, ?, ?, ?, ?, ?, ?, ?)
					""", period.id(), period.month().atDay(1), period.dishRevenue(), period.consumptionCost(),
					period.actualFoodCost(), period.ingredientProfit(), period.countedById(), period.countedAt(),
					period.closedById(), period.closedAt(), period.closeKey());
			for (var line : seed.inventoryLines(period.month())) {
				jdbc.update("""
						INSERT INTO inventory_lines (id, version, period_id, ingredient_id, opening_quantity,
						opening_value, purchased_quantity, purchased_value, actual_closing_quantity,
						average_unit_price, closing_value, consumption_cost, notes)
						VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
						""", derivedId("inventory-line", period.id() + ":" + line.ingredientKey()), period.id(),
						line.ingredientId(), line.openingQuantity(), line.openingValue(), line.purchasedQuantity(),
						line.purchasedValue(), line.closingQuantity(), line.averageUnitPrice(), line.closingValue(),
						line.consumptionCost(), line.notes());
			}
		}
	}


	private void insertSettingsAndAcceptance(FoodCostSeed seed) {
		var settings = seed.settings();
		jdbc.update(
				"""
						INSERT INTO business_settings (id, version, target_food_cost, tax_rate, recommended_dish_count,
						minimum_deposit_rate, maximum_deposit_rate, default_equipment_reserve_rate,
						quotation_validity_days, temporary_hold_hours, qr_validity_minutes,
						minimum_advance_booking_days, maximum_advance_booking_days, minimum_serving_tables,
						dish_change_deadline_days, table_change_deadline_days, maximum_table_reduction_rate,
						free_delivery_radius_km, delivery_fee_per_km, reference_radius_km, staff_arrival_before_hours,
						equipment_cleaning_buffer_hours, maximum_working_hours_per_day, minimum_rest_hours_between_shifts,
						setup_tables_per_server, serving_tables_per_cook, minimum_cooks, drivers_per_ten_tables,
						compensation_exempt_loss_rate, money_rounding_unit, maximum_failed_login_attempts,
						effective_at, updated_by_id, holiday_surcharge_rate, tet_surcharge_rate)
						VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
						""",
				settings.id(), settings.targetFoodCost(), settings.taxRate(), settings.recommendedDishCount(),
				settings.minimumDepositRate(), settings.maximumDepositRate(), settings.defaultEquipmentReserveRate(),
				settings.quotationValidityDays(), settings.temporaryHoldHours(), settings.qrValidityMinutes(),
				settings.minimumAdvanceBookingDays(), settings.maximumAdvanceBookingDays(),
				settings.minimumServingTables(), settings.dishChangeDeadlineDays(), settings.tableChangeDeadlineDays(),
				settings.maximumTableReductionRate(), settings.freeDeliveryRadiusKm(), settings.deliveryFeePerKm(),
				settings.referenceRadiusKm(), settings.staffArrivalBeforeHours(),
				settings.equipmentCleaningBufferHours(), settings.maximumWorkingHoursPerDay(),
				settings.minimumRestHoursBetweenShifts(), settings.setupTablesPerServer(),
				settings.servingTablesPerCook(), settings.minimumCooks(), settings.driversPerTenTables(),
				settings.compensationExemptLossRate(), settings.moneyRoundingUnit(),
				settings.maximumFailedLoginAttempts(), settings.effectiveAt(), settings.updatedById(),
				settings.holidaySurchargeRate(), settings.tetSurchargeRate());
		for (var tier : settings.depositRefundTiers()) {
			jdbc.update("INSERT INTO deposit_refund_tiers (settings_id, minimum_days, refund_rate) VALUES (?, ?, ?)",
					settings.id(), tier.minimumDays(), tier.refundRate());
		}
		var acceptance = seed.acceptance();
		var sourcePeriod = seed.periods().stream()
				.filter(period -> period.month().equals(acceptance.sourcePeriodMonth())).findFirst()
				.orElseThrow(IllegalStateException::new);
		jdbc.update("""
				INSERT INTO target_food_cost_acceptances (id, source_period_id, source_month, source_close_key,
				target_food_cost, settings_id, effective_at, accepted_by_id, request_key)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
				""", acceptance.id(), sourcePeriod.id(), acceptance.sourcePeriodMonth().atDay(1),
				acceptance.sourceCloseKey(), acceptance.targetFoodCost(), settings.id(), acceptance.effectiveAt(),
				acceptance.acceptedById(), acceptance.requestKey());
	}


	private void insertProposal(FoodCostSeed seed) {
		var proposal = seed.proposal();
		jdbc.update("""
				INSERT INTO price_proposal_batches (id, version, month, calculation_at, from_date, to_date,
				created_at, source, status) VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?)
				""", proposal.id(), proposal.month().atDay(1), proposal.calculationAt(), proposal.fromDate(),
				proposal.toDate(), proposal.createdAt(), proposal.source().name(), proposal.status().name());
		for (var line : proposal.lines()) {
			jdbc.update("""
					INSERT INTO price_proposal_lines (id, version, batch_id, ingredient_id, previous_price,
					proposed_price, selected_price, status, processed_by_id, processed_at, decision_idempotency_key)
					VALUES (?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?)
					""", line.id(), proposal.id(), line.ingredientId(), line.previousPrice(), line.proposedPrice(),
					line.selectedPrice(), line.status() == null ? null : line.status().name(), line.processedById(),
					line.processedAt(), line.decisionKey());
			if (line.selectedPrice() != null) {
				jdbc.update("UPDATE ingredients SET current_price = ?, version = version + 1 WHERE id = ?",
						line.selectedPrice(), line.ingredientId());
			}
		}
	}


	void insertRun(FoodCostSeed seed) {
		jdbc.update("""
				INSERT INTO catalog_seed_runs (family, version, checksum, applied_at,
				category_count, ingredient_count, dish_count, recipe_line_count)
				VALUES ('food-cost', ?, ?, current_timestamp, 0, 0, 0, 0)
				""", seed.version(), seed.checksum());
	}


	private static UUID derivedId(String type, String key) {
		return UUID.nameUUIDFromBytes(
				("mastercookvn:food-cost-seed:v1:" + type + ":" + key).getBytes(StandardCharsets.UTF_8));
	}


}
