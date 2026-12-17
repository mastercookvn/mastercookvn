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
import mastercookvn.mastercookvn.inventory.InventoryPeriod;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderChannel;
import mastercookvn.mastercookvn.persistence.DomainTypes.OrderStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;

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
