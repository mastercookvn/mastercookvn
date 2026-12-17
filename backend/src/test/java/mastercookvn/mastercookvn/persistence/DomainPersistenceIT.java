package mastercookvn.mastercookvn.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.booking.MealDish;
import mastercookvn.mastercookvn.booking.Order;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishCategory;
import mastercookvn.mastercookvn.catalog.Ingredient;
import mastercookvn.mastercookvn.catalog.RecipeLine;
import mastercookvn.mastercookvn.contracts.Contract;
import mastercookvn.mastercookvn.contracts.MealCancellation;
import mastercookvn.mastercookvn.inventory.InventoryPeriod;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.settings.BusinessSettings;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
class DomainPersistenceIT {

	@PersistenceContext
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;


	@Test
	void entityRefactorRetainsColumnMapping() {
		var meal = persistMeal();
		meal.setEquipmentStartsAt(meal.getStartsAt().minusHours(2));
		meal.setEquipmentEndsAt(meal.getEndsAt().plusHours(12));
		meal.setContactName("Người liên hệ");
		meal.setContactPhone("0900000999");
		var cancellation = new MealCancellation();
		cancellation.setMeal(meal);
		cancellation.setRecordedBy(meal.getOrder().getCreatedBy());
		cancellation.setRequestedAt(meal.getStartsAt().minusDays(20));
		cancellation.setReason("Thay đổi kế hoạch");
		cancellation.setHoursRemaining(new BigDecimal("480.123456"));
		cancellation.setRefundBasisDeposit(new BigDecimal("1000000"));
		cancellation.setExcessPrepayment(new BigDecimal("200000"));
		cancellation.setRefundRate(new BigDecimal("0.5"));
		cancellation.setProcessingFee(new BigDecimal("10000"));
		cancellation.setRefundAmount(new BigDecimal("690000"));
		cancellation.setRetainedAmount(new BigDecimal("510000"));
		cancellation.setAgreedAdditionalCharge(new BigDecimal("30000"));
		cancellation.setAgreementNotes("Chi phí đã thống nhất");
		entityManager.persist(cancellation);
		BusinessSettings settings = persistSettings(meal.getOrder().getCreatedBy());
		entityManager.flush();
		entityManager.clear();

		var storedMeal = entityManager.find(Meal.class, meal.getId());
		assertThat(storedMeal.getEquipmentStartsAt().toInstant()).isEqualTo(meal.getEquipmentStartsAt().toInstant());
		assertThat(storedMeal.getEquipmentEndsAt().toInstant()).isEqualTo(meal.getEquipmentEndsAt().toInstant());
		assertThat(storedMeal.getOriginalServingTables()).isEqualTo(10);
		assertThat(storedMeal.getServingTables()).isEqualTo(10);
		assertThat(storedMeal.getSetupTables()).isEqualTo(10);
		assertThat(storedMeal.getSetupChairs()).isEqualTo(100);
		assertThat(storedMeal.getPlannedStaffByPosition())
				.containsExactlyEntriesOf(java.util.Map.of(StaffPosition.COOK, 2));
		assertThat(storedMeal.getContactName()).isEqualTo("Người liên hệ");
		assertThat(storedMeal.getContactPhone()).isEqualTo("0900000999");
		var storedCancellation = entityManager.find(MealCancellation.class, cancellation.getId());
		assertThat(storedCancellation.getHoursRemaining()).isEqualByComparingTo("480.123456");
		assertThat(storedCancellation.getRefundBasisDeposit()).isEqualByComparingTo("1000000");
		assertThat(storedCancellation.getExcessPrepayment()).isEqualByComparingTo("200000");
		assertThat(storedCancellation.getRefundRate()).isEqualByComparingTo("0.5");
		assertThat(storedCancellation.getProcessingFee()).isEqualByComparingTo("10000");
		assertThat(storedCancellation.getRefundAmount()).isEqualByComparingTo("690000");
		assertThat(storedCancellation.getRetainedAmount()).isEqualByComparingTo("510000");
		assertThat(storedCancellation.getAgreedAdditionalCharge()).isEqualByComparingTo("30000");
		assertThat(storedCancellation.getAgreementNotes()).isEqualTo("Chi phí đã thống nhất");
		var storedSettings = entityManager.find(BusinessSettings.class, settings.getId());
		assertThat(storedSettings.getTargetFoodCost()).isEqualByComparingTo("0.35");
		assertThat(storedSettings.getTaxRate()).isEqualByComparingTo("0.08");
		assertThat(storedSettings.getRecommendedDishCount()).isEqualTo(6);
		assertThat(storedSettings.getMinimumDepositRate()).isEqualByComparingTo("0.5");
		assertThat(storedSettings.getMaximumDepositRate()).isEqualByComparingTo("1");
		assertThat(storedSettings.getDefaultEquipmentReserveRate()).isEqualByComparingTo("0.1");
		assertThat(storedSettings.getQuotationValidityDays()).isEqualTo(7);
		assertThat(storedSettings.getTemporaryHoldHours()).isEqualTo(24);
		assertThat(storedSettings.getQrValidityMinutes()).isEqualTo(15);
		assertThat(storedSettings.getMinimumAdvanceBookingDays()).isEqualTo(3);
		assertThat(storedSettings.getMaximumAdvanceBookingDays()).isEqualTo(90);
		assertThat(storedSettings.getMinimumServingTables()).isEqualTo(2);
		assertThat(storedSettings.getDishChangeDeadlineDays()).isEqualTo(5);
		assertThat(storedSettings.getTableChangeDeadlineDays()).isEqualTo(3);
		assertThat(storedSettings.getMaximumTableReductionRate()).isEqualByComparingTo("0.15");
		assertThat(storedSettings.getDepositRefundTiers()).containsExactlyInAnyOrderEntriesOf(
				java.util.Map.of(30, new BigDecimal("1.00000000"), 15, new BigDecimal("0.50000000")));
		assertThat(storedSettings.getFreeDeliveryRadiusKm()).isEqualByComparingTo("10.123456");
		assertThat(storedSettings.getDeliveryFeePerKm()).isEqualByComparingTo("15000");
		assertThat(storedSettings.getReferenceRadiusKm()).isEqualByComparingTo("20.654321");
		assertThat(storedSettings.getStaffArrivalBeforeHours()).isEqualTo(3);
		assertThat(storedSettings.getEquipmentCleaningBufferHours()).isEqualTo(12);
		assertThat(storedSettings.getMaximumWorkingHoursPerDay()).isEqualTo(11);
		assertThat(storedSettings.getMinimumRestHoursBetweenShifts()).isEqualTo(8);
		assertThat(storedSettings.getSetupTablesPerServer()).isEqualTo(4);
		assertThat(storedSettings.getServingTablesPerCook()).isEqualTo(5);
		assertThat(storedSettings.getMinimumCooks()).isEqualTo(1);
		assertThat(storedSettings.getDriversPerTenTables()).isEqualTo(2);
		assertThat(storedSettings.getCompensationExemptLossRate()).isEqualByComparingTo("0.01");
		assertThat(storedSettings.getMoneyRoundingUnit()).isEqualByComparingTo("500");
		assertThat(storedSettings.getMaximumFailedLoginAttempts()).isEqualTo(5);
		assertThat(storedSettings.getUpdatedBy().getId()).isEqualTo(meal.getOrder().getCreatedBy().getId());
		assertThat(storedSettings.getEffectiveAt().toInstant()).isEqualTo(settings.getEffectiveAt().toInstant());
		assertThat(jdbc.queryForObject("SELECT refund_amount FROM meal_cancellations WHERE id = ?", BigDecimal.class,
				cancellation.getId())).isEqualByComparingTo("690000");
		assertThat(jdbc.queryForObject("SELECT setup_chairs FROM meals WHERE id = ?", Integer.class, meal.getId()))
				.isEqualTo(100);
		assertThat(jdbc.queryForObject("SELECT maximum_working_hours_per_day FROM business_settings WHERE id = ?",
				Integer.class, settings.getId())).isEqualTo(11);
	}


	@Test
	void migrationPreservesManagerHistoryAndInventoryConstraints() {
		assertThat(jdbc.queryForList("""
				SELECT script FROM flyway_schema_history WHERE success
				""", String.class)).contains("V8__remember_manager_assignment.sql", "V13__inventory_workflow.sql");

		var account = persistMeal().getOrder().getCreatedBy();
		entityManager.flush();
		jdbc.update("UPDATE account_administration_guard SET manager_ever_assigned = false WHERE id = 1");
		assertThat(jdbc.queryForObject("""
				SELECT manager_ever_assigned FROM account_administration_guard WHERE id = 1
				""", Boolean.class)).isFalse();
		assertThat(jdbc.update("""
				INSERT INTO account_roles (account_id, role_id)
				SELECT ?, id FROM roles WHERE code = 'BRANCH_MANAGER'
				""", account.getId())).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				SELECT manager_ever_assigned FROM account_administration_guard WHERE id = 1
				""", Boolean.class)).isTrue();
		assertThat(jdbc.update("DELETE FROM account_roles WHERE account_id = ?", account.getId())).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				SELECT manager_ever_assigned FROM account_administration_guard WHERE id = 1
				""", Boolean.class)).isTrue();

		var receiptConstraints = jdbc.queryForList("""
				SELECT pg_get_constraintdef(oid) FROM pg_constraint
				WHERE conrelid = 'ingredient_purchases'::regclass AND convalidated
				""", String.class);
		assertThat(receiptConstraints)
				.anySatisfy(definition -> assertThat(definition).contains("UNIQUE (idempotency_key)"))
				.anySatisfy(definition -> assertThat(definition)
						.contains("FOREIGN KEY (updated_by_id) REFERENCES accounts(id)"))
				.anySatisfy(definition -> assertThat(definition).contains("CHECK", "(updated_by_id IS NULL)",
						"(updated_at IS NULL)"));

		var eventConstraints = jdbc.queryForList("""
				SELECT pg_get_constraintdef(oid) FROM pg_constraint
				WHERE conrelid = 'inventory_period_events'::regclass AND convalidated
				""", String.class);
		assertThat(eventConstraints).anySatisfy(definition -> assertThat(definition).contains("PRIMARY KEY (id)"))
				.anySatisfy(definition -> assertThat(definition).contains("UNIQUE (idempotency_key)"))
				.anySatisfy(definition -> assertThat(definition)
						.contains("FOREIGN KEY (period_id) REFERENCES inventory_periods(id)"))
				.anySatisfy(
						definition -> assertThat(definition).contains("FOREIGN KEY (actor_id) REFERENCES accounts(id)"))
				.anySatisfy(definition -> assertThat(definition).contains("CHECK", "event_type", "'RETURNED_TO_COUNT'",
						"'REOPENED'"))
				.anySatisfy(definition -> assertThat(definition).contains("CHECK", "btrim(reason)", "<> ''"));
	}


	@Test
	void persistsExactRecipeQuantitiesWithCompositeForeignKeys() {
		var dish = persistDish();
		var ingredient = new Ingredient();
		ingredient.setName("Gạo");
		ingredient.setStandardUnit("kg");
		ingredient.setCurrentPrice(new BigDecimal("12345"));
		ingredient.setActive(true);
		entityManager.persist(ingredient);

		var key = new RecipeLine.Key(dish.getId(), ingredient.getId());
		var recipe = new RecipeLine();
		recipe.setId(key);
		recipe.setDish(dish);
		recipe.setIngredient(ingredient);
		recipe.setStandardQuantity(new BigDecimal("0.123456"));
		entityManager.persist(recipe);
		entityManager.flush();
		entityManager.clear();

		var stored = entityManager.find(RecipeLine.class, key);
		assertThat(stored.getStandardQuantity()).isEqualByComparingTo("0.123456");
		assertThat(stored.getIngredient().getCurrentPrice()).isEqualByComparingTo("12345");
		assertThat(stored.getDish().getId()).isEqualTo(dish.getId());
	}


	@Test
	void keepsMealSnapshotsIndependentOfCatalogChangesAndPreservesTheScheduledInstant() {
		var meal = persistMeal();
		var dish = persistDish();
		var snapshot = new MealDish();
		snapshot.setMeal(meal);
		snapshot.setDish(dish);
		snapshot.setDishNameSnapshot(dish.getName());
		snapshot.setStandardUnitPriceSnapshot(dish.getStandardPrice());
		entityManager.persist(snapshot);
		entityManager.flush();

		dish.setName("Tên mới");
		dish.setStandardPrice(new BigDecimal("999999"));
		entityManager.flush();
		entityManager.clear();

		var stored = entityManager.find(MealDish.class, snapshot.getId());
		assertThat(stored.getDishNameSnapshot()).isEqualTo("Cơm chiên");
		assertThat(stored.getStandardUnitPriceSnapshot()).isEqualByComparingTo("1234567890123456789");
		assertThat(stored.getDish().getName()).isEqualTo("Tên mới");
		assertThat(stored.getMeal().getStartsAt().toInstant()).isEqualTo(meal.getStartsAt().toInstant());
		assertThat(stored.getMeal().getPlannedStaffByPosition()).containsEntry(StaffPosition.COOK, 2);
	}


	@Test
	void storesDraftInventoryMonthsAsDatesWithoutInventingCalculatedValues() {
		var period = new InventoryPeriod();
		period.setMonth(YearMonth.of(2026, 12));
		entityManager.persist(period);
		entityManager.flush();
		entityManager.clear();

		var stored = entityManager.find(InventoryPeriod.class, period.getId());
		assertThat(stored.getMonth()).isEqualTo(YearMonth.of(2026, 12));
		assertThat(stored.getStatus()).isNull();
		assertThat(stored.getActualFoodCost()).isNull();
		assertThat(jdbc
				.queryForObject("SELECT month FROM inventory_periods WHERE id = ?", java.sql.Date.class, period.getId())
				.toLocalDate()).isEqualTo("2026-12-01");
	}


	@Test
	void permitsOnlyOneContractPerOrder() {
		var meal = persistMeal();
		persistContract(meal.getOrder());
		entityManager.flush();

		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO contracts
				    (id, number, order_id, content_snapshot, total_value, issued_at, deposit_deadline, status)
				VALUES (?, ?, ?, 'snapshot', 1000000, now(), now() + interval '1 day', 'ACTIVE')
				""", UUID.randomUUID(), UUID.randomUUID().toString(), meal.getOrder().getId()))
				.isInstanceOf(DataIntegrityViolationException.class);
	}


	@Test
	void rejectsPaperConfirmationsWithoutSignedAttachments() {
		var meal = persistMeal();
		var contract = persistContract(meal.getOrder());
		entityManager.flush();

		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO document_confirmations
				    (id, contract_id, method, signer_name, signed_at, recorded_by_id)
				VALUES (?, ?, 'PAPER', 'Khách hàng', now(), ?)
				""", UUID.randomUUID(), contract.getId(), meal.getOrder().getCreatedBy().getId()))
				.isInstanceOf(DataIntegrityViolationException.class);
	}


	@Test
	void rejectsEquipmentStockThatDoesNotBalance() {
		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO equipment_types
				    (id, name, unit, basis, minimum, compensation, owned, ready, in_use, damaged, active)
				VALUES (?, 'Chén', 'cái', 'MANUAL', 0, 10000, 10, 8, 3, 0, true)
				""", UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class);
	}


	@Test
	void rejectsRecipeReferencesToMissingCatalogRecords() {
		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO recipe_lines (dish_id, ingredient_id, standard_quantity)
				VALUES (?, ?, 1)
				""", UUID.randomUUID(), UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class);
	}


	@Test
	void rejectsDuplicateOpenAddendaForTheSameMeal() {
		var meal = persistMeal();
		var contract = persistContract(meal.getOrder());
		entityManager.flush();
		var sql = """
				INSERT INTO addenda
				    (id, contract_id, meal_id, number, type, content_before, content_after,
				     difference, extra_deposit, status, created_by_id, created_at)
				VALUES (?, ?, ?, ?, 'menu change', 'before', 'after', 0, 0, 'PENDING', ?, now())
				""";
		jdbc.update(sql, UUID.randomUUID(), contract.getId(), meal.getId(), UUID.randomUUID().toString(),
				meal.getOrder().getCreatedBy().getId());

		assertThatThrownBy(() -> jdbc.update(sql, UUID.randomUUID(), contract.getId(), meal.getId(),
				UUID.randomUUID().toString(), meal.getOrder().getCreatedBy().getId()))
				.isInstanceOf(DataIntegrityViolationException.class);
	}


	@Test
	void detectsStaleEntityVersions() {
		var dish = persistDish();
		entityManager.flush();
		jdbc.update("UPDATE dishes SET version = version + 1 WHERE id = ?", dish.getId());
		dish.setName("Stale change");

		assertThatThrownBy(entityManager::flush).isInstanceOf(jakarta.persistence.OptimisticLockException.class);
	}


	private BusinessSettings persistSettings(Account actor) {
		var settings = new BusinessSettings();
		settings.setTargetFoodCost(new BigDecimal("0.35"));
		settings.setTaxRate(new BigDecimal("0.08"));
		settings.setRecommendedDishCount(6);
		settings.setMinimumDepositRate(new BigDecimal("0.5"));
		settings.setMaximumDepositRate(BigDecimal.ONE);
		settings.setDefaultEquipmentReserveRate(new BigDecimal("0.1"));
		settings.setQuotationValidityDays(7);
		settings.setTemporaryHoldHours(24);
		settings.setQrValidityMinutes(15);
		settings.setMinimumAdvanceBookingDays(3);
		settings.setMaximumAdvanceBookingDays(90);
		settings.setMinimumServingTables(2);
		settings.setDishChangeDeadlineDays(5);
		settings.setTableChangeDeadlineDays(3);
		settings.setMaximumTableReductionRate(new BigDecimal("0.15"));
		settings.getDepositRefundTiers().put(30, BigDecimal.ONE);
		settings.getDepositRefundTiers().put(15, new BigDecimal("0.5"));
		settings.setFreeDeliveryRadiusKm(new BigDecimal("10.123456"));
		settings.setDeliveryFeePerKm(new BigDecimal("15000"));
		settings.setReferenceRadiusKm(new BigDecimal("20.654321"));
		settings.setStaffArrivalBeforeHours(3);
		settings.setEquipmentCleaningBufferHours(12);
		settings.setMaximumWorkingHoursPerDay(11);
		settings.setMinimumRestHoursBetweenShifts(8);
		settings.setSetupTablesPerServer(4);
		settings.setServingTablesPerCook(5);
		settings.setMinimumCooks(1);
		settings.setDriversPerTenTables(2);
		settings.setCompensationExemptLossRate(new BigDecimal("0.01"));
		settings.setMoneyRoundingUnit(new BigDecimal("500"));
		settings.setMaximumFailedLoginAttempts(5);
		settings.setEffectiveAt(OffsetDateTime.parse("2026-12-01T00:00:00+07:00"));
		settings.setUpdatedBy(actor);
		entityManager.persist(settings);
		return settings;
	}


	private Dish persistDish() {
		var category = new DishCategory();
		category.setName("Món chính");
		category.setActive(true);
		entityManager.persist(category);
		var dish = new Dish();
		dish.setCategory(category);
		dish.setName("Cơm chiên");
		dish.setStandardPrice(new BigDecimal("1234567890123456789"));
		dish.setAvailable(true);
		entityManager.persist(dish);
		return dish;
	}


	private Meal persistMeal() {
		var customer = new Customer();
		customer.setName("Khách hàng");
		customer.setPhone(UUID.randomUUID().toString());
		entityManager.persist(customer);
		var account = new Account();
		account.setPhone(customer.getPhone());
		account.setPasswordHash("test-only-hash");
		account.setDisplayName(customer.getName());
		account.setStatus("test");
		account.setCustomer(customer);
		entityManager.persist(account);
		var order = new Order();
		order.setCode(UUID.randomUUID().toString());
		order.setCustomer(customer);
		order.setCreatedBy(account);
		order.setChannel(OrderChannel.ONLINE);
		order.setStatus(OrderStatus.ACCEPTED);
		order.setCreatedAt(OffsetDateTime.parse("2026-12-02T10:00:00+07:00"));
		entityManager.persist(order);
		var meal = new Meal();
		meal.setOrder(order);
		meal.setEventType("Tiệc gia đình");
		meal.setAddress("Thành phố Hồ Chí Minh");
		meal.setStartsAt(OffsetDateTime.parse("2026-12-20T18:00:00+07:00"));
		meal.setEndsAt(meal.getStartsAt().plusHours(3));
		meal.setOriginalServingTables(10);
		meal.setServingTables(10);
		meal.setSetupTables(10);
		meal.setSetupChairs(100);
		meal.setStatus(MealStatus.PLANNED);
		meal.getPlannedStaffByPosition().put(StaffPosition.COOK, 2);
		entityManager.persist(meal);
		return meal;
	}


	private Contract persistContract(Order order) {
		var contract = new Contract();
		contract.setNumber(UUID.randomUUID().toString());
		contract.setOrder(order);
		contract.setContentSnapshot("Nội dung hợp đồng");
		contract.setTotalValue(new BigDecimal("1000000"));
		contract.setIssuedAt(order.getCreatedAt());
		contract.setDepositDeadline(order.getCreatedAt().plusDays(3));
		contract.setStatus(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT);
		entityManager.persist(contract);
		return contract;
	}
}
