package mastercookvn.mastercookvn.equipment;

import static mastercookvn.mastercookvn.equipment.EquipmentDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.api.ApiTypes.EquipmentBasis;
import mastercookvn.mastercookvn.api.ApiTypes.EquipmentDamageAction;
import mastercookvn.mastercookvn.api.ApiTypes.EquipmentIssueStatus;
import mastercookvn.mastercookvn.api.ApiTypes.PageQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
@Import(EquipmentServiceIT.TestAccount.class)
class EquipmentServiceIT {
	private static final PageQuery DEFAULT_PAGE = new PageQuery(null, null, null);

	private static final AtomicReference<UUID> SIGNED_IN = new AtomicReference<>();

	@TestConfiguration
	static class TestAccount {
		@Bean
		CurrentAccount currentAccount() {
			return new CurrentAccount() {
				@Override
				public Optional<UUID> accountId() {
					return Optional.ofNullable(SIGNED_IN.get());
				}


				@Override
				public UUID requireAccountId() {
					return accountId().orElseThrow();
				}
			};
		}
	}

	@Autowired
	private EquipmentOperations equipment;

	@PersistenceContext
	private EntityManager entityManager;

	private UUID accountId;

	@BeforeEach
	void signIn() {
		accountId = UUID.randomUUID();
		String suffix = accountId.toString().substring(0, 8);
		insert("insert into accounts (id, phone, password_hash, display_name, status) values (?1, ?2, 'x', 'IT', 'ACTIVE')",
				accountId, "09" + suffix);
		SIGNED_IN.set(accountId);
	}


	@Test
	void recordsPurchasesOnceAndHandlesDamagedStock() {
		EquipmentTypeView plate = createType("ITEQ Dĩa", 3);
		UUID key = UUID.randomUUID();
		EquipmentPurchaseInput purchase = new EquipmentPurchaseInput(OffsetDateTime.now(), "Chợ", null, "ghi chú",
				List.of(new EquipmentPurchaseLineInput(plate.id(), 10, new BigDecimal("20000"))));

		EquipmentPurchaseView first = equipment.purchase(key, purchase);
		EquipmentPurchaseView replay = equipment.purchase(key, purchase);
		flushAndClear();

		assertThat(replay.id()).isEqualTo(first.id());
		assertThat(first.total()).isEqualByComparingTo("200000");
		assertThat(first.lines().getFirst().nameSnapshot()).isEqualTo("ITEQ Dĩa");
		EquipmentStockView stock = equipment.stock("iteq dĩa", null, DEFAULT_PAGE).items().getFirst();
		assertThat(stock.ownedQuantity()).isEqualTo(10);
		assertThat(stock.readyQuantity()).isEqualTo(10);
		assertThat(equipment.stock("iteq", true, DEFAULT_PAGE).items()).isEmpty();
		assertThat(equipment.purchases(null, null, plate.id(), DEFAULT_PAGE).items()).hasSize(1);

		setStock(plate.id(), 10, 7, 0, 3);
		UUID damageKey = UUID.randomUUID();
		DamageHandlingInput restore = new DamageHandlingInput(EquipmentDamageAction.RESTORE, 2, "đã sửa",
				OffsetDateTime.now());
		equipment.handleDamage(plate.id(), damageKey, restore);
		equipment.handleDamage(plate.id(), damageKey, restore);
		equipment.handleDamage(plate.id(), UUID.randomUUID(),
				new DamageHandlingInput(EquipmentDamageAction.DISPOSE, 1, "vỡ", OffsetDateTime.now()));
		flushAndClear();

		EquipmentStockView afterDamage = equipment.stock("iteq", null, DEFAULT_PAGE).items().getFirst();
		assertThat(afterDamage.readyQuantity()).isEqualTo(9);
		assertThat(afterDamage.damagedQuantity()).isZero();
		assertThat(afterDamage.ownedQuantity()).isEqualTo(9);
		assertThat(equipment.damageHistory(plate.id(), DEFAULT_PAGE).items()).hasSize(2);
		assertThatThrownBy(() -> equipment.handleDamage(plate.id(), UUID.randomUUID(), restore))
				.isInstanceOf(DamageQuantityExceededException.class);
	}


	@Test
	void issuesAndCountsEquipmentForMeal() {
		EquipmentTypeView bowl = createType("ITEQ Chén", 0);
		setStock(bowl.id(), 20, 20, 0, 0);
		UUID mealId = insertMeal("PREPARING", "ACTIVE");
		assertThat(equipment.issuePlan(mealId)).isEmpty();
		insertReservation(mealId, bowl.id(), 10);
		assertThat(equipment.issuePlan(mealId)).containsOnlyKeys(bowl.id()).containsEntry(bowl.id(), 10);
		assertThatThrownBy(() -> equipment.issueDetail(mealId)).isInstanceOf(EquipmentIssueNotFoundException.class);
		insert("insert into meal_compensation_prices (meal_id, equipment_type_id, name_snapshot, unit_price_snapshot) values (?1, ?2, 'Chén', 15000)",
				mealId, bowl.id());

		IssueView draft = equipment.draft(mealId, new IssueInput(List.of(new IssueLineInput(bowl.id(), 10))));
		assertThat(draft.status()).isEqualTo(EquipmentIssueStatus.DRAFT);
		assertThat(draft.lines().getFirst().plannedQuantity()).isEqualTo(10);
		IssueView redraft = equipment.draft(mealId, new IssueInput(List.of(new IssueLineInput(bowl.id(), 12))));
		assertThat(redraft.id()).isEqualTo(draft.id());
		assertThat(redraft.lines()).hasSize(1);
		assertThat(redraft.lines().getFirst().quantity()).isEqualTo(12);

		UUID key = UUID.randomUUID();
		IssueView issued = equipment.issue(draft.id(), key);
		equipment.issue(draft.id(), key);
		flushAndClear();
		assertThat(issued.status()).isEqualTo(EquipmentIssueStatus.ISSUED);
		EquipmentStockView stock = equipment.stock("iteq", null, DEFAULT_PAGE).items().getFirst();
		assertThat(stock.readyQuantity()).isEqualTo(8);
		assertThat(stock.inUseQuantity()).isEqualTo(12);
		assertThatThrownBy(() -> equipment.cancelDraft(draft.id(), UUID.randomUUID()))
				.isInstanceOf(EquipmentIssueNotDraftException.class);

		UUID lineId = equipment.issueDetail(mealId).lines().getFirst().id();
		CountInput notYetServed = new CountInput(OffsetDateTime.now(), true,
				List.of(new CountLineInput(lineId, 9, 2, 1, 3, "vỡ")));
		assertThatThrownBy(() -> equipment.count(draft.id(), UUID.randomUUID(), notYetServed))
				.isInstanceOf(MealNotReadyForCountException.class);

		setMealStatus(mealId, "AWAITING_COUNT");
		assertThatThrownBy(() -> equipment.count(draft.id(), UUID.randomUUID(),
				new CountInput(OffsetDateTime.now(), true, List.of(new CountLineInput(lineId, 9, 2, 2, 3, null)))))
				.isInstanceOf(CountMismatchException.class);

		CountView saved = equipment.count(draft.id(), UUID.randomUUID(),
				new CountInput(OffsetDateTime.now(), false, List.of(new CountLineInput(lineId, 12, 0, 0, 0, null))));
		assertThat(saved.confirmed()).isFalse();
		assertThat(equipment.stock("iteq", null, DEFAULT_PAGE).items().getFirst().inUseQuantity()).isEqualTo(12);

		UUID countKey = UUID.randomUUID();
		CountInput confirmed = new CountInput(OffsetDateTime.now(), true,
				List.of(new CountLineInput(lineId, 9, 2, 1, 3, "vỡ")));
		CountView counted = equipment.count(draft.id(), countKey, confirmed);
		CountView replay = equipment.count(draft.id(), countKey, confirmed);
		flushAndClear();

		assertThat(counted.confirmed()).isTrue();
		assertThat(replay.id()).isEqualTo(counted.id());
		assertThat(counted.totalCompensation()).isEqualByComparingTo("45000");
		EquipmentStockView finalStock = equipment.stock("iteq", null, DEFAULT_PAGE).items().getFirst();
		assertThat(finalStock.ownedQuantity()).isEqualTo(19);
		assertThat(finalStock.readyQuantity()).isEqualTo(17);
		assertThat(finalStock.inUseQuantity()).isZero();
		assertThat(finalStock.damagedQuantity()).isEqualTo(2);
		assertThat(equipment.issueDetail(mealId).countReportId()).isEqualTo(counted.id());
		assertThat(mealStatus(mealId)).isEqualTo("AWAITING_SETTLEMENT");
		assertThatThrownBy(() -> equipment.count(draft.id(), UUID.randomUUID(), confirmed))
				.isInstanceOf(EquipmentCountConfirmedException.class);
	}


	@Test
	void refusesToIssueMoreThanReadyStockNotHeldForOtherMeals() {
		EquipmentTypeView pot = createType("ITEQ Nồi", 0);
		setStock(pot.id(), 10, 10, 0, 0);
		UUID mealId = insertMeal("PREPARING", "ACTIVE");
		UUID otherMealId = insertMeal("CONFIRMED", "ACTIVE");
		insertReservation(mealId, pot.id(), 6);
		insertReservation(otherMealId, pot.id(), 5);

		IssueView draft = equipment.draft(mealId, new IssueInput(List.of(new IssueLineInput(pot.id(), 6))));

		assertThatThrownBy(() -> equipment.issue(draft.id(), UUID.randomUUID()))
				.isInstanceOf(InsufficientEquipmentException.class).hasMessageContaining("ITEQ Nồi");
		assertThat(equipment.stock("iteq", null, DEFAULT_PAGE).items().getFirst().readyQuantity()).isEqualTo(10);

		IssueView cancelled = equipment.cancelDraft(draft.id(), UUID.randomUUID());
		assertThat(cancelled.status()).isEqualTo(EquipmentIssueStatus.CANCELLED);
		assertThat(equipment.cancelDraft(draft.id(), UUID.randomUUID()).status())
				.isEqualTo(EquipmentIssueStatus.CANCELLED);
	}


	@Test
	void sameKeyDifferentPayloadDoesNotMoveStock() {
		EquipmentTypeView plate = createType("ITEQ Replay", 0);
		UUID key = UUID.randomUUID();
		EquipmentPurchaseView original = equipment.purchase(key, new EquipmentPurchaseInput(OffsetDateTime.now(), "Chợ",
				null, null, List.of(new EquipmentPurchaseLineInput(plate.id(), 10, new BigDecimal("20000")))));
		EquipmentPurchaseView replay = equipment.purchase(key, new EquipmentPurchaseInput(OffsetDateTime.now(), "Khác",
				null, null, List.of(new EquipmentPurchaseLineInput(plate.id(), 50, new BigDecimal("90000")))));
		flushAndClear();

		assertThat(replay.id()).isEqualTo(original.id());
		assertThat(replay.total()).isEqualByComparingTo("200000");
		assertThat(replay.lines().getFirst().quantity()).isEqualTo(10);
		EquipmentStockView stock = equipment.stock("iteq replay", null, DEFAULT_PAGE).items().getFirst();
		assertThat(stock.ownedQuantity()).isEqualTo(10);
		assertThat(stock.readyQuantity()).isEqualTo(10);
		assertThat(stock.inUseQuantity()).isZero();
		assertThat(stock.damagedQuantity()).isZero();
	}


	@Test
	void countAtOnePercentChargesNothing() {
		EquipmentTypeView plate = createType("ITEQ Threshold", 0);
		setStock(plate.id(), 100, 100, 0, 0);
		UUID mealId = insertMeal("PREPARING", "ACTIVE");
		insertReservation(mealId, plate.id(), 100);
		insert("insert into meal_compensation_prices (meal_id, equipment_type_id, name_snapshot, unit_price_snapshot) values (?1, ?2, 'Snapshot', 15000)",
				mealId, plate.id());
		IssueView draft = equipment.draft(mealId, new IssueInput(List.of(new IssueLineInput(plate.id(), 100))));
		IssueView issued = equipment.issue(draft.id(), UUID.randomUUID());
		setMealStatus(mealId, "AWAITING_COUNT");

		CountView counted = equipment.count(issued.id(), UUID.randomUUID(), new CountInput(OffsetDateTime.now(), true,
				List.of(new CountLineInput(issued.lines().getFirst().id(), 99, 0, 1, 1, "mất"))));
		flushAndClear();

		assertThat(counted.totalCompensation()).isEqualByComparingTo("0");
		assertThat(counted.lines().getFirst().customerLiableQuantity()).isZero();
		EquipmentStockView stock = equipment.stock("iteq threshold", null, DEFAULT_PAGE).items().getFirst();
		assertThat(stock.ownedQuantity()).isEqualTo(99);
		assertThat(stock.readyQuantity()).isEqualTo(99);
		assertThat(stock.inUseQuantity()).isZero();
		assertThat(stock.damagedQuantity()).isZero();
	}


	@Test
	void countAboveThresholdDoesNotDeductThresholdAgain() {
		EquipmentTypeView plate = createType("ITEQ Above", 0);
		setStock(plate.id(), 100, 100, 0, 0);
		UUID mealId = insertMeal("PREPARING", "ACTIVE");
		insertReservation(mealId, plate.id(), 100);
		insert("insert into meal_compensation_prices (meal_id, equipment_type_id, name_snapshot, unit_price_snapshot) values (?1, ?2, 'Snapshot', 15000)",
				mealId, plate.id());
		IssueView draft = equipment.draft(mealId, new IssueInput(List.of(new IssueLineInput(plate.id(), 100))));
		IssueView issued = equipment.issue(draft.id(), UUID.randomUUID());
		equipment.updateType(plate.id(), new EquipmentTypeInput("Changed", "cái", EquipmentBasis.MANUAL, null, null, 0,
				new BigDecimal("90000"), true));
		setMealStatus(mealId, "AWAITING_COUNT");
		UUID key = UUID.randomUUID();
		CountInput request = new CountInput(OffsetDateTime.now(), true,
				List.of(new CountLineInput(issued.lines().getFirst().id(), 98, 1, 1, 2, "vỡ và mất")));

		CountView counted = equipment.count(issued.id(), key, request);
		assertThat(equipment.count(issued.id(), key, request).id()).isEqualTo(counted.id());
		flushAndClear();

		assertThat(counted.totalCompensation()).isEqualByComparingTo("30000");
		assertThat(counted.lines().getFirst().customerLiableQuantity()).isEqualTo(2);
		assertThat(counted.lines().getFirst().compensationUnitPriceSnapshot()).isEqualByComparingTo("15000");
		EquipmentStockView stock = equipment.stock("Changed", null, DEFAULT_PAGE).items().getFirst();
		assertThat(stock.ownedQuantity()).isEqualTo(99);
		assertThat(stock.readyQuantity()).isEqualTo(98);
		assertThat(stock.inUseQuantity()).isZero();
		assertThat(stock.damagedQuantity()).isEqualTo(1);
		assertThat(stock.ownedQuantity())
				.isEqualTo(stock.readyQuantity() + stock.inUseQuantity() + stock.damagedQuantity());
	}


	private EquipmentTypeView createType(String name, int minimum) {
		return equipment.createType(new EquipmentTypeInput(name, "cái", EquipmentBasis.MANUAL, null, null, minimum,
				new BigDecimal("15000"), true));
	}


	private void setStock(UUID typeId, int owned, int ready, int inUse, int damaged) {
		flushAndClear();
		insert("update equipment_types set owned = ?2, ready = ?3, in_use = ?4, damaged = ?5 where id = ?1", typeId,
				owned, ready, inUse, damaged);
		flushAndClear();
	}


	private UUID insertMeal(String status, String contractStatus) {
		UUID customerId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();
		UUID mealId = UUID.randomUUID();
		String suffix = mealId.toString().substring(0, 8);
		insert("insert into customers (id, name, phone) values (?1, 'IT', ?2)", customerId, "08" + suffix);
		insert("insert into orders (id, code, customer_id, created_by_id, channel, status, created_at) values (?1, ?2, ?3, ?4, 'ONLINE', 'ACCEPTED', now())",
				orderId, "IT-" + suffix, customerId, accountId);
		insert("insert into meals (id, order_id, event_type, address, starts_at, ends_at, equipment_starts_at, equipment_ends_at, original_serving_tables, serving_tables, setup_tables, setup_chairs, status) values (?1, ?2, 'Tiệc', 'HCM', now() + interval '1 day', now() + interval '1 day 4 hours', now() + interval '1 day', now() + interval '2 days', 10, 10, 10, 10, ?3)",
				mealId, orderId, status);
		insert("insert into contracts (id, number, order_id, content_snapshot, total_value, issued_at, deposit_deadline, status) values (?1, ?2, ?3, '{}', 1000, now(), now() + interval '1 day', ?4)",
				UUID.randomUUID(), "HD-" + suffix, orderId, contractStatus);
		return mealId;
	}


	private void insertReservation(UUID mealId, UUID typeId, int quantity) {
		insert("insert into equipment_reservations (id, meal_id, equipment_type_id, quantity, starts_at, ends_at, status, issued) values (?1, ?2, ?3, ?4, now() + interval '1 day', now() + interval '2 days', 'CONFIRMED', false)",
				UUID.randomUUID(), mealId, typeId, quantity);
	}


	private void setMealStatus(UUID mealId, String status) {
		insert("update meals set status = ?2 where id = ?1", mealId, status);
		flushAndClear();
	}


	private String mealStatus(UUID mealId) {
		return (String) entityManager.createNativeQuery("select status from meals where id = ?1")
				.setParameter(1, mealId).getSingleResult();
	}


	private void insert(String sql, Object... parameters) {
		var query = entityManager.createNativeQuery(sql);
		for (int index = 0; index < parameters.length; index++) {
			query.setParameter(index + 1, parameters[index]);
		}
		query.executeUpdate();
	}


	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}
}
