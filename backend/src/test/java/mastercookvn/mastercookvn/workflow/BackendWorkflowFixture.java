package mastercookvn.mastercookvn.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.AccountDtos.LoginTokens;
import mastercookvn.mastercookvn.attachments.ObjectStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@ActiveProfiles({"api", "integration-test"})
@Import(BackendWorkflowFixture.Configuration.class)
@Transactional
abstract class BackendWorkflowFixture {
	@Autowired
	protected MockMvc http;

	@Autowired
	protected JdbcTemplate jdbc;

	@Autowired
	protected JsonMapper json;

	@Autowired
	private EntityManager entities;

	@Autowired
	private PasswordEncoder passwords;

	@Autowired
	private PlatformTransactionManager transactions;

	@Autowired
	private ObjectStorage storage;

	@Autowired
	protected WorkflowClock clock;

	protected LoginTokens manager;

	protected LoginTokens customer;

	protected String token;

	protected String event;

	protected String managerPhone;

	protected UUID managerId;

	protected UUID dish;

	protected UUID equipment;

	protected JsonNode contract;

	protected UUID order;

	protected List<UUID> meals;

	protected List<UUID> staff;

	private final List<UUID> uploads = new ArrayList<>();

	@BeforeEach
	void prepareHttpWorkflow() throws Exception {
		clock.value = Instant.parse("2027-01-01T18:00:00Z");
		event = "E5-" + UUID.randomUUID();
		managerId = UUID.randomUUID();
		managerPhone = phone();
		var seed = new TransactionTemplate(transactions);
		seed.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		seed.executeWithoutResult(ignored -> {
			jdbc.update("""
					insert into accounts(id,phone,password_hash,display_name,status)
					values (?,?,?,'E5 operator','ACTIVE')
					""", managerId, managerPhone, passwords.encode("test-password"));
			jdbc.update(
					"insert into account_roles(account_id,role_id) select ?,id from roles where code='BRANCH_MANAGER'",
					managerId);
		});
		manager = login(managerPhone);
		token = manager.accessToken();
		var category = command("/dish-categories", Map.of("name", event, "sortOrder", 0, "active", true));
		dish = id(command("/dishes",
				Map.of("categoryId", id(category), "name", event, "standardPrice", 100000, "available", true)));
		equipment = id(command("/equipment-types", Map.of("name", event, "unit", "cái", "basis", "MANUAL", "rate", 1,
				"reserveRate", 0, "minimumQuantity", 0, "compensationUnitPrice", 15000, "active", true)));
		command("/equipment-purchases", Map.of("enteredAt", now(), "supplierName", event, "lines",
				List.of(Map.of("equipmentTypeId", equipment, "quantity", 4, "unitPrice", 10000))));
		staff = new ArrayList<>();
		for (int index = 0; index < 2; index++) {
			staff.add(id(command("/staff", Map.of("name", event + index, "phone", phone(), "type", "TEMPORARY",
					"position", "SERVER", "active", true))));
		}
		token = null;
		var response = http.perform(post("/api/v1/auth/registrations").with(request -> {
			request.setRemoteAddr("2001:db8:" + UUID.randomUUID().toString().substring(0, 4) + "::2");
			return request;
		}).contentType("application/json")
				.content(json.writeValueAsString(Map.of("name", event, "phone", phone(), "password", "test-password"))))
				.andExpect(status().isCreated()).andReturn().getResponse();
		customer = json.readValue(response.getContentAsString(), LoginTokens.class);
		token = customer.accessToken();
	}


	@AfterEach
	void removeOnlyOwnedCommittedUploadFixture() {
		if (TestTransaction.isActive()) {
			TestTransaction.end();
		}
		for (var attachment : uploads) {
			var key = jdbc.queryForObject("select storage_key from attachments where id = ?", String.class, attachment);
			storage.delete(key);
		}
		var cleanup = new TransactionTemplate(transactions);
		cleanup.executeWithoutResult(ignored -> {
			jdbc.update("delete from attachment_uploads where uploaded_by_id = ?", managerId);
			for (var attachment : uploads) {
				jdbc.update("delete from attachments where id = ? and uploaded_by_id = ?", attachment, managerId);
			}
			jdbc.update("delete from account_roles where account_id = ?", managerId);
			jdbc.update("delete from accounts where id = ?", managerId);
		});
		uploads.clear();
	}


	protected void submit() throws Exception {
		var start = OffsetDateTime.parse("2027-01-12T11:00:00+07:00");
		var input = Map.of("eventType", event, "address", "Hà Nội", "startsAt", start, "endsAt", start.plusHours(3),
				"servingTables", 1, "setupTables", 1, "setupChairs", 10, "dishIds", List.of(dish), "services",
				List.of());
		token = customer.accessToken();
		var submitted = command("/orders", Map.of("meals", List.of(input, input)));
		order = id(submitted);
		meals = new ArrayList<>();
		token = manager.accessToken();
		for (var meal : submitted.get("meals")) {
			var mealId = id(meal);
			meals.add(mealId);
			change("/meals/" + mealId + "/survey", Map.of("distanceKm", 0, "answers",
					List.of(Map.of("sortOrder", 0, "question", "Điện", "answer", "Có")), "agreedSurcharge", 0));
			change("/meals/" + mealId + "/resource-plan",
					Map.of("equipmentStartsAt", start, "equipmentEndsAt", start.plusHours(15), "plannedStaffByPosition",
							Map.of("SERVER", 1), "manualEquipment",
							List.of(Map.of("equipmentTypeId", equipment, "quantity", 1))));
		}
		var accepted = command("/orders/" + order + "/acceptance",
				Map.of("terms", "E5 điều khoản", "surcharges", List.of()));
		contract = read("/contracts/" + accepted.get("contractId").asText());
	}


	protected void activate() throws Exception {
		token = customer.accessToken();
		command("/contracts/" + id(contract) + "/online-confirmation",
				Map.of("accepted", true, "contentVersion", contract.get("contentVersion").asText()));
		token = manager.accessToken();
		pay(50000, 50000);
	}


	protected JsonNode pay(int first, int second) throws Exception {
		var allocations = new ArrayList<Map<String, Object>>();
		if (first > 0)
			allocations.add(Map.of("mealId", meals.get(0), "amount", first));
		if (second > 0)
			allocations.add(Map.of("mealId", meals.get(1), "amount", second));
		return command("/contracts/" + id(contract) + "/manual-payments",
				Map.of("amount", first + second, "method", "CASH", "occurredAt", now(), "referenceCode",
						UUID.randomUUID().toString(), "allocations", allocations));
	}


	protected JsonNode prepareIssue(UUID meal) throws Exception {
		token = manager.accessToken();
		step(meal, "START_PREPARATION");
		var draft = change("/meals/" + meal + "/equipment-issue",
				Map.of("lines", List.of(Map.of("equipmentTypeId", equipment, "quantity", 1))));
		return command("/equipment-issues/" + id(draft) + "/confirmation", null);
	}


	protected void finish(UUID meal, JsonNode issue) throws Exception {
		step(meal, "START_SERVICE");
		step(meal, "FINISH_SERVICE");
		count(issue);
	}


	protected void count(JsonNode issue) throws Exception {
		change("/equipment-issues/" + id(issue) + "/count",
				Map.of("countedAt", now(), "confirm", true, "lines",
						List.of(Map.of("issueLineId", id(issue.get("lines").get(0)), "returnedGood", 1, "damaged", 0,
								"lost", 0, "customerLiableQuantity", 0))));
	}


	protected void step(UUID meal, String action) throws Exception {
		command("/meals/" + meal + "/progress", Map.of("action", action));
	}


	protected JsonNode cancel(List<UUID> selected) throws Exception {
		token = customer.accessToken();
		var preview = command("/orders/" + order + "/cancellation-requests",
				Map.of("mealIds", selected, "reason", "E5 hủy"));
		return preview.get("confirmed").asBoolean()
				? preview
				: command("/cancellation-requests/" + id(preview) + "/confirmation", null);
	}


	protected UUID evidence() throws Exception {
		token = manager.accessToken();
		var response = http
				.perform(multipart("/api/v1/attachments")
						.file(new MockMultipartFile("file", "evidence.png", "image/png",
								new byte[]{(byte) 0x89, 80, 78, 71, 13, 10, 26, 10, 1}))
						.param("purpose", "REFUND_EVIDENCE").header("Idempotency-Key", UUID.randomUUID())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated()).andReturn().getResponse();
		var attachment = id(json.readTree(response.getContentAsString()));
		uploads.add(attachment);
		return attachment;
	}


	protected JsonNode command(String path, Object input) throws Exception {
		return exchange(post("/api/v1" + path), input);
	}


	protected JsonNode change(String path, Object input) throws Exception {
		return exchange(put("/api/v1" + path), input);
	}


	protected JsonNode read(String path) throws Exception {
		return exchange(get("/api/v1" + path), null);
	}


	protected JsonNode exchange(MockHttpServletRequestBuilder request, Object input) throws Exception {
		request.header("Idempotency-Key", UUID.randomUUID());
		if (token != null)
			request.header("Authorization", "Bearer " + token);
		if (input != null)
			request.contentType("application/json").content(json.writeValueAsString(input));
		var response = http.perform(request).andExpect(status().is2xxSuccessful()).andReturn().getResponse();
		entities.flush();
		entities.clear();
		return response.getContentAsString().isBlank() ? null : json.readTree(response.getContentAsString());
	}


	protected LoginTokens login(String phone) throws Exception {
		var response = http.perform(post("/api/v1/auth/session").with(request -> {
			request.setRemoteAddr("2001:db8:" + UUID.randomUUID().toString().substring(0, 4) + "::1");
			return request;
		}).contentType("application/json")
				.content(json.writeValueAsString(Map.of("phone", phone, "password", "test-password"))))
				.andExpect(status().isOk()).andReturn().getResponse();
		return json.readValue(response.getContentAsString(), LoginTokens.class);
	}


	protected OffsetDateTime now() {
		return OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
	}


	protected static UUID id(JsonNode value) {
		return UUID.fromString(value.get("id").asText());
	}


	private static String phone() {
		return "09" + String.format("%08d", Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 100_000_000L));
	}

	@TestConfiguration
	static class Configuration {
		@Bean
		@Primary
		WorkflowClock workflowClock() {
			return new WorkflowClock();
		}
	}

	static class WorkflowClock extends Clock {
		Instant value = Instant.parse("2027-01-01T18:00:00Z");
		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}


		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}


		@Override
		public Instant instant() {
			return value;
		}
	}
}
