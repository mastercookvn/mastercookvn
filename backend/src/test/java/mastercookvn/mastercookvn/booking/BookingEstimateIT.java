package mastercookvn.mastercookvn.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static mastercookvn.mastercookvn.booking.BookingDtos.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.catalog.Dish;
import mastercookvn.mastercookvn.catalog.DishCategory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@ActiveProfiles({"integration-test", "api"})
@Import(BookingEstimateIT.TestClock.class)
@Transactional
class BookingEstimateIT {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private JsonMapper json;

	@Test
	void anonymousEstimateReadsServerCatalogAndDoesNotPersistBookingOrHolds() throws Exception {
		var category = new DishCategory();
		category.setName("Estimate-" + UUID.randomUUID());
		category.setActive(true);
		entityManager.persist(category);
		var dish = new Dish();
		dish.setCategory(category);
		dish.setName("Món tạm tính");
		dish.setStandardPrice(new BigDecimal("1000250"));
		dish.setAvailable(true);
		entityManager.persist(dish);
		entityManager.flush();
		var before = counts();
		var meal = MealInput.builder().eventType("Tiệc tự chọn").address("Hà Nội")
				.startsAt(OffsetDateTime.parse("2027-01-10T11:00:00+07:00"))
				.endsAt(OffsetDateTime.parse("2027-01-10T14:00:00+07:00")).servingTables(1).setupTables(1)
				.setupChairs(10).dishIds(List.of(dish.getId())).services(List.of()).build();
		mvc.perform(post("/api/v1/estimates").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(new EstimateInput(List.of(meal, meal))))).andExpect(status().isOk())
				.andExpect(jsonPath("$.binding").value(false)).andExpect(jsonPath("$.total").value(2001000))
				.andExpect(jsonPath("$.meals[0].deliveryFeePending").value(true))
				.andExpect(jsonPath("$.meals[0].price.roundingDifference").value(250))
				.andExpect(jsonPath("$.warnings.length()").value(2));
		entityManager.flush();
		assertThat(counts()).isEqualTo(before);
		dish.setAvailable(false);
		entityManager.flush();
		mvc.perform(post("/api/v1/estimates").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(new EstimateInput(List.of(meal))))).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_BOOKING"));
		assertThat(counts()).isEqualTo(before);
	}


	private List<Long> counts() {
		return List.of("orders", "meals", "contracts", "equipment_reservations", "staff_assignments").stream()
				.map(table -> jdbc.queryForObject("select count(*) from " + table, Long.class)).toList();
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class TestClock {
		@Bean
		@Primary
		Clock estimateClock() {
			return Clock.fixed(Instant.parse("2027-01-01T18:00:00Z"), ZoneOffset.UTC);
		}
	}
}
