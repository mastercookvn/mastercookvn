package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.booking.BookingDtos.*;
import static mastercookvn.mastercookvn.contracts.ContractDtos.*;
import static mastercookvn.mastercookvn.payments.PaymentDtos.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.api.ApiTypes.ManualPaymentMethod;
import mastercookvn.mastercookvn.booking.BookingService;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishCategory;
import mastercookvn.mastercookvn.equipment.EquipmentType;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis;
import mastercookvn.mastercookvn.payments.PaymentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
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
public abstract class ContractWorkflowFixture {
	protected static final UUID ACTOR = UUID.fromString("353355bc-31d2-4556-a618-3e8f65827657");

	protected static final OffsetDateTime NOW = OffsetDateTime.parse("2027-01-01T18:00:00Z");

	@Autowired
	protected BookingService bookings;

	@Autowired
	protected ContractService contracts;

	@Autowired
	protected PaymentService payments;

	@Autowired
	protected EntityManager entities;

	@Autowired
	protected JdbcTemplate jdbc;

	protected ContractView issued;

	@BeforeEach
	void prepareWorkflow() {
		var customer = new Customer();
		customer.setName("Khách xác nhận");
		customer.setPhone("0900567891");
		entities.persist(customer);
		entities.flush();
		jdbc.update("""
				insert into accounts(id,phone,password_hash,display_name,status,customer_id)
				values (?,'0900567891','fixture-only','Khách','ACTIVE',?)
				""", ACTOR, customer.getId());
		var category = new DishCategory();
		category.setName("Activation-" + UUID.randomUUID());
		category.setActive(true);
		entities.persist(category);
		var dish = new Dish();
		dish.setCategory(category);
		dish.setName("Món");
		dish.setStandardPrice(dishPrice());
		dish.setAvailable(true);
		entities.persist(dish);
		var equipment = new EquipmentType();
		equipment.setName("Activation gear");
		equipment.setUnit("cái");
		equipment.setBasis(EquipmentBasis.MANUAL);
		equipment.setRate(BigDecimal.ONE);
		equipment.setReserve(BigDecimal.ZERO);
		equipment.setCompensation(compensationPrice());
		equipment.setOwned(2);
		equipment.setReady(2);
		equipment.setActive(true);
		entities.persist(equipment);
		entities.flush();
		role("CUSTOMER");
		var meal = MealInput.builder().eventType("Tiệc").address("Địa điểm").startsAt(mealStartsAt())
				.endsAt(mealStartsAt().plusHours(3)).servingTables(servingTables()).setupTables(servingTables())
				.setupChairs(10).dishIds(List.of(dish.getId())).services(List.of()).build();
		var order = bookings.createOrder(UUID.randomUUID(), new CustomerOrderInput(null, List.of(meal, meal)));
		role("CONSULTANT");
		for (var item : order.meals()) {
			bookings.survey(item.id(), new SurveyInput(BigDecimal.ZERO, null,
					List.of(new SurveyAnswerInput(0, "Điện", "Có")), BigDecimal.ZERO, null));
			bookings.resourcePlan(item.id(), new ResourcePlanInput(item.startsAt(), item.endsAt().plusHours(12),
					Map.of(), List.of(new EquipmentDemandInput(equipment.getId(), 1))));
		}
		issued = contracts.issue(order.id(), UUID.randomUUID(), new IssueContractInput("Điều khoản", List.of()));
	}


	protected int servingTables() {
		return 1;
	}


	protected BigDecimal dishPrice() {
		return new BigDecimal("100000");
	}


	protected OffsetDateTime mealStartsAt() {
		return OffsetDateTime.parse("2027-01-12T11:00:00+07:00");
	}


	protected BigDecimal compensationPrice() {
		return new BigDecimal("15000");
	}


	@AfterEach
	void clearSecurity() {
		SecurityContextHolder.clearContext();
	}


	protected static void role(String role) {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("actor", "unused",
				AuthorityUtils.createAuthorityList("ROLE_" + role)));
	}


	protected ManualPaymentInput deposit(String reference) {
		return new ManualPaymentInput(new BigDecimal("100000"), ManualPaymentMethod.CASH, NOW, reference, null,
				issued.issuedMeals().stream().map(meal -> new AllocationInput(meal.mealId(), new BigDecimal("50000")))
						.toList());
	}


	protected void expireAtBoundary() {
		jdbc.update("update contracts set issued_at = ?, deposit_deadline = ? where id = ?", NOW.minusHours(1), NOW,
				issued.id());
		entities.clear();
	}
}
