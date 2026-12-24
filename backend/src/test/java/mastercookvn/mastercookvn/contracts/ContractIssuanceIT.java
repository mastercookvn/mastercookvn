package mastercookvn.mastercookvn.contracts;

import static org.assertj.core.api.Assertions.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.booking.BookingService;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishCategory;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Import(ContractIssuanceIT.Configuration.class)
@Transactional
class ContractIssuanceIT {
	private static final UUID ACTOR = UUID.fromString("353355bc-31d2-4556-a618-3e8f65827657");

	@Autowired
	private BookingService bookings;

	@Autowired
	private ContractService contracts;

	@Autowired
	private EntityManager entities;

	@Autowired
	private JdbcTemplate jdbc;

	private OrderView order;

	private Dish dish;

	private EquipmentType equipment;

	@BeforeEach
	void prepare() {
		var customer = new Customer();
		customer.setName("Khách hợp đồng");
		customer.setPhone("0900567891");
		customer.setContactAddress("1 Đường Thử");
		entities.persist(customer);
		entities.flush();
		jdbc.update("""
				insert into accounts(id, phone, password_hash, display_name, status, customer_id)
				values (?, '0900567891', 'not-a-login-hash', 'Khách', 'ACTIVE', ?)
				""", ACTOR, customer.getId());
		var category = new DishCategory();
		category.setName("Contract-" + UUID.randomUUID());
		category.setActive(true);
		entities.persist(category);
		dish = new Dish();
		dish.setCategory(category);
		dish.setName("Món đã chốt");
		dish.setStandardPrice(new BigDecimal("100000"));
		dish.setAvailable(true);
		entities.persist(dish);
		equipment = new EquipmentType();
		equipment.setName("Dụng cụ hợp đồng");
		equipment.setUnit("cái");
		equipment.setBasis(EquipmentBasis.MANUAL);
		equipment.setRate(BigDecimal.ONE);
		equipment.setReserve(BigDecimal.ZERO);
		equipment.setCompensation(new BigDecimal("15000"));
		equipment.setOwned(4);
		equipment.setReady(4);
		equipment.setActive(true);
		entities.persist(equipment);
		entities.flush();
		role("CUSTOMER");
		var meal = MealInput.builder().eventType("Tiệc").address("Địa điểm")
				.startsAt(OffsetDateTime.parse("2027-01-12T11:00:00+07:00"))
				.endsAt(OffsetDateTime.parse("2027-01-12T14:00:00+07:00")).servingTables(1).setupTables(1)
				.setupChairs(10).dishIds(List.of(dish.getId())).services(List.of()).build();
		order = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(meal, meal)));
		role("CONSULTANT");
		for (var item : order.meals()) {
			bookings.survey(item.id(), new SurveyInput(BigDecimal.ZERO, null,
					List.of(new SurveyAnswerInput(0, "Điện", "Có")), BigDecimal.ZERO, null));
			bookings.resourcePlan(item.id(), new ResourcePlanInput(item.startsAt(), item.endsAt().plusHours(12),
					Map.of(), List.of(new EquipmentDemandInput(equipment.getId(), 2))));
		}
	}


	@AfterEach
	void clearRole() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void acceptCreatesOneContractAndEveryHold() {
		var issued = contracts.issue(order.id(), UUID.randomUUID(), input("Điều khoản"));
		assertThat(issued.issuedMeals()).hasSize(2);
		assertThat(issued.currentTotalValue()).isEqualByComparingTo("200000");
		assertThat(issued.requiredDeposit()).isEqualByComparingTo("100000");
		assertThat(issued.depositDeadline()).isEqualTo(issued.issuedAt().plusHours(24));
		assertThat(issued.quotationValidUntil()).isEqualTo(issued.issuedAt().plusDays(7));
		assertThat(jdbc.queryForObject("select count(*) from contracts where order_id = ?", Long.class, order.id()))
				.isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				select sum(r.quantity) from equipment_reservations r join meals m on m.id = r.meal_id
				where m.order_id = ? and r.status = 'TEMPORARY'
				""", Long.class, order.id())).isEqualTo(4);
		assertThat(bookings.order(order.id()).status().name()).isEqualTo("ACCEPTED");
		assertThat(issued.issuedMeals())
				.allSatisfy(meal -> assertThat(meal.compensationPrices().getFirst().unitPriceSnapshot())
						.isEqualByComparingTo("15000"));
	}


	@Test
	void oneShortMealRollsBackWholeAcceptance() {
		equipment.setOwned(3);
		equipment.setReady(3);
		entities.flush();
		assertThatThrownBy(() -> contracts.issue(order.id(), UUID.randomUUID(), input("Điều khoản")))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
		assertThat(jdbc.queryForObject("select count(*) from contracts where order_id = ?", Long.class, order.id()))
				.isZero();
		assertThat(jdbc.queryForObject("""
				select count(*) from equipment_reservations r join meals m on m.id = r.meal_id where m.order_id = ?
				""", Long.class, order.id())).isZero();
		assertThat(jdbc.queryForObject("select status from orders where id = ?", String.class, order.id()))
				.isEqualTo("PENDING");
	}


	@Test
	void changedReplayPayloadConflicts() {
		var key = UUID.randomUUID();
		var first = contracts.issue(order.id(), key, input("Điều khoản"));
		assertThat(contracts.issue(order.id(), key, input("Điều khoản"))).isEqualTo(first);
		assertThatThrownBy(() -> contracts.issue(order.id(), key, input("Khác")))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
	}


	@Test
	void catalogAndSettingsChangesDoNotRewriteIssuedContent() {
		var key = UUID.randomUUID();
		var first = contracts.issue(order.id(), key, input("Không đổi"));
		dish.setName("Tên mới");
		dish.setStandardPrice(new BigDecimal("900000"));
		equipment.setCompensation(new BigDecimal("99000"));
		jdbc.update("update business_settings set tax_rate = 0.5");
		entities.flush();
		entities.clear();
		assertThat(contracts.issue(order.id(), key, input("Không đổi"))).isEqualTo(first);
		var read = contracts.contract(first.id());
		assertThat(read.policySnapshot().taxRate()).isEqualByComparingTo(first.policySnapshot().taxRate())
				.isNotEqualByComparingTo("0.5");
		assertThat(read.customerAddress()).isEqualTo("1 Đường Thử");
	}


	@Test
	void rejectionRecordsReasonAndActor() {
		var rejected = bookings.reject(order.id(), new RejectOrder(" Không phục vụ được "));
		assertThat(rejected.status().name()).isEqualTo("REJECTED");
		assertThat(rejected.rejectionReason()).isEqualTo("Không phục vụ được");
		assertThat(rejected.meals()).allSatisfy(meal -> {
			assertThat(meal.status().name()).isEqualTo("CANCELLED");
			assertThat(meal.statusUpdatedById()).isEqualTo(ACTOR);
		});
	}


	@Test
	void previewIsReadOnlyAndVersionTracksContent() {
		var first = contracts.preview(order.id(), input("Một"));
		var same = contracts.preview(order.id(), input("Một"));
		var changed = contracts.preview(order.id(), input("Hai"));
		assertThat(first.contentVersion()).isEqualTo(same.contentVersion()).isNotEqualTo(changed.contentVersion());
		assertThat(jdbc.queryForObject("select count(*) from contracts where order_id = ?", Long.class, order.id()))
				.isZero();
		assertThat(jdbc.queryForObject("select count(*) from equipment_reservations", Long.class)).isZero();
	}


	@Test
	void acceptanceAndCompatibilityRoutesShareOneAtomicResult() throws Exception {
		var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
				.standaloneSetup(new mastercookvn.mastercookvn.booking.BookingController(bookings),
						new ContractController(contracts))
				.build();
		var key = UUID.randomUUID();
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.post("/api/v1/orders/{id}/acceptance", order.id()).header("Idempotency-Key", key)
				.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
				.content("{\"terms\":\"Điều khoản\",\"surcharges\":[]}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status")
						.value("ACCEPTED"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.contractId")
						.isNotEmpty());
		var id = jdbc.queryForObject("select id from contracts where order_id = ?", UUID.class, order.id());
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.post("/api/v1/orders/{id}/contract", order.id()).header("Idempotency-Key", key)
				.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
				.content("{\"terms\":\"Điều khoản\",\"surcharges\":[]}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isCreated())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.id")
						.value(id.toString()));
		assertThat(jdbc.queryForObject("select count(*) from contracts where order_id = ?", Long.class, order.id()))
				.isEqualTo(1);
	}


	@Test
	void missingSurveyInactiveDishAndForeignSurchargeCannotBeIssued() {
		var foreign = new IssueContractInput("Điều khoản",
				List.of(new AgreedSurcharge(UUID.randomUUID(), BigDecimal.ZERO, null)));
		assertThatThrownBy(() -> contracts.preview(order.id(), foreign))
				.isInstanceOf(mastercookvn.mastercookvn.booking.BookingConflictException.class);
		dish.setAvailable(false);
		entities.flush();
		assertThatThrownBy(() -> contracts.preview(order.id(), input("Điều khoản")))
				.isInstanceOf(mastercookvn.mastercookvn.booking.BookingConflictException.class);
		dish.setAvailable(true);
		entities.flush();
		jdbc.update("delete from survey_answers where survey_id in (select id from site_surveys where meal_id = ?)",
				order.meals().getFirst().id());
		jdbc.update("delete from site_surveys where meal_id = ?", order.meals().getFirst().id());
		entities.clear();
		assertThatThrownBy(() -> contracts.preview(order.id(), input("Điều khoản")))
				.isInstanceOf(mastercookvn.mastercookvn.booking.BookingConflictException.class);
		assertThat(jdbc.queryForObject("select count(*) from contracts where order_id = ?", Long.class, order.id()))
				.isZero();
	}


	private static IssueContractInput input(String terms) {
		return new IssueContractInput(terms, List.of());
	}


	private static void role(String value) {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("actor", "n/a",
				AuthorityUtils.createAuthorityList("ROLE_" + value)));
	}

	@TestConfiguration
	static class Configuration {
		@Bean
		@Primary
		CurrentAccount contractActor() {
			return new CurrentAccount() {
				public java.util.Optional<UUID> accountId() {
					return java.util.Optional.of(ACTOR);
				}


				public UUID requireAccountId() {
					return ACTOR;
				}
			};
		}


		@Bean
		@Primary
		Clock contractClock() {
			return Clock.fixed(Instant.parse("2027-01-01T18:00:00Z"), ZoneOffset.UTC);
		}
	}
}
