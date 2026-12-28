package mastercookvn.mastercookvn.api;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import mastercookvn.mastercookvn.accounts.AccountOperations;
import mastercookvn.mastercookvn.accounts.AuthenticationOperations;
import mastercookvn.mastercookvn.accounts.ReviewAccountOperations;
import mastercookvn.mastercookvn.accounts.ReviewAuthenticationOperations;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("api-review")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiReviewContractIT {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private JsonMapper mapper;

	@Autowired
	private ApplicationContext context;

	private JsonNode api;

	@Test
	void featureFiltersKeepFlatQueryNamesRequiredDatesAndDefaults() {
		var expected = java.util.Map.of("/api/v1/orders", Set.of("status", "mealFrom", "mealTo", "q", "customerId"),
				"/api/v1/contracts/{contractId}/transactions", Set.of("type", "status", "from", "to"), "/api/v1/staff",
				Set.of("q", "position", "type", "active"), "/api/v1/staff-assignments",
				Set.of("from", "to", "staffId", "mealId", "cancelled"), "/api/v1/reports/revenue",
				Set.of("from", "to", "groupBy", "eventType"), "/api/v1/reports/equipment",
				Set.of("from", "to", "equipmentTypeId", "belowMinimum"), "/api/v1/reviews",
				Set.of("from", "to", "rating", "eventType"));
		expected.forEach((path, names) -> {
			var parameters = api.path("paths").path(path).path("get").path("parameters");
			Set<String> queryNames = new HashSet<>();
			parameters.forEach(parameter -> {
				if (parameter.path("in").asString().equals("query")) {
					queryNames.add(parameter.path("name").asString());
				}
			});
			Set<String> allNames = new HashSet<>(names);
			allNames.addAll(Set.of("page", "size", "sort"));
			assertThat(queryNames).as(path).containsExactlyInAnyOrderElementsOf(allNames);
			if (Set.of("/api/v1/staff-assignments", "/api/v1/reports/revenue", "/api/v1/reports/equipment",
					"/api/v1/reviews").contains(path)) {
				parameters.forEach(parameter -> {
					if (Set.of("from", "to").contains(parameter.path("name").asString())) {
						assertThat(parameter.path("required").asBoolean()).as(path).isTrue();
					}
				});
			}
		});
		api.path("paths").path("/api/v1/reports/revenue").path("get").path("parameters").forEach(parameter -> {
			if (parameter.path("name").asString().equals("groupBy")) {
				assertThat(parameter.path("schema").path("default").asString()).isEqualTo("MONTH");
			}
		});
	}


	@BeforeAll
	void loadContract() throws Exception {
		String json = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
				.getContentAsString();
		api = mapper.readTree(json);
	}


	@Test
	void reviewProfileNeedsNoDatabaseAndServesSwagger() throws Exception {
		assertThat(context.getBeansOfType(DataSource.class)).isEmpty();
		assertThat(context.getBeansOfType(JwtDecoder.class)).isEmpty();
		assertThat(context.getBean(AuthenticationOperations.class)).isInstanceOf(ReviewAuthenticationOperations.class);
		assertThat(context.getBean(AccountOperations.class)).isInstanceOf(ReviewAccountOperations.class);
		assertThat(context.getEnvironment().getProperty("server.address")).isEqualTo("127.0.0.1");
		mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
		mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
		mvc.perform(get("/api/v1/business-settings")).andExpect(status().isNotImplemented());
		mvc.perform(post("/api/v1/auth/session").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
				.content("""
						{"phone":"0901234567","password":"review-only"}
						""")).andExpect(status().isNotImplemented())
				.andExpect(content()
						.contentTypeCompatibleWith(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON));
	}


	@Test
	void dishImageSourcesAreExposedAndValidReviewCallsRemainUnimplemented() throws Exception {
		assertThat(api.at("/components/schemas/DishInput/properties").propertyNames()).contains("imageId",
				"externalImageUrl");
		assertThat(api.at("/components/schemas/DishView/properties").propertyNames()).contains("imageId", "imageUrl",
				"externalImageUrl");
		String request = """
				{"categoryId":"00000000-0000-0000-0000-000000000001",
				 "name":"Gà hấp","externalImageUrl":"http://example.com/a.jpg",
				 "standardPrice":450000,"available":true}
				""";
		mvc.perform(post("/api/v1/dishes").contentType("application/json").content(request))
				.andExpect(status().isNotImplemented());
		mvc.perform(put("/api/v1/dishes/00000000-0000-0000-0000-000000000002").contentType("application/json")
				.content(request)).andExpect(status().isNotImplemented());
		mvc.perform(get("/api/v1/dishes")).andExpect(status().isNotImplemented());
	}


	@Test
	void surveyAgreementIsExposedSeparatelyFromTheMealPrice() {
		assertThat(api.at("/components/schemas/SurveyView/properties").propertyNames()).contains("agreedSurcharge",
				"surchargeReason");
		assertThat(api.at("/components/schemas/PriceBreakdown/properties").propertyNames()).contains("surcharge");
	}


	@Test
	void authContractUsesBearerAndJsonRefreshRatherThanCookies() throws Exception {
		var schemes = api.path("components").path("securitySchemes");
		assertThat(schemes.path("bearerAuth").path("scheme").asString()).isEqualTo("bearer");
		assertThat(schemes.has("sessionCookie")).isFalse();
		assertThat(api.path("paths").has("/api/v1/auth/csrf")).isFalse();
		assertThat(api.path("components").path("schemas").path("LoginTokens").path("properties").propertyNames())
				.contains("accessToken", "refreshToken", "expiresIn", "account", "tokenType");
		mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("""
				{"refreshToken":"review-only"}
				""")).andExpect(status().isNotImplemented());
		mvc.perform(delete("/api/v1/auth/session").contentType("application/json").content("""
				{"refreshToken":"review-only"}
				""")).andExpect(status().isNotImplemented());
	}


	@Test
	void reviewHasNoAuthenticationWorkersAndDocumentsOnlyPublicAccountFields() {
		assertThat(context.getBeansOfType(mastercookvn.mastercookvn.accounts.AuthRateLimitService.class)).isEmpty();
		assertThat(context.getBeansOfType(mastercookvn.mastercookvn.accounts.AuthenticationCleanupJob.class)).isEmpty();
		assertThat(context.getBeansOfType(mastercookvn.mastercookvn.accounts.BootstrapAdminService.class)).isEmpty();
		assertThat(api.path("components").path("schemas").path("AccountView").path("properties").propertyNames())
				.containsExactlyInAnyOrder("id", "displayName", "phone", "roles", "locked", "customerId", "staffId");
	}


	@Test
	void accountContractsHaveStableOperationIdsAndRegistrationReturnsTokens() {
		Set<String> ids = new HashSet<>();
		api.path("paths").properties().stream()
				.filter(entry -> entry.getKey().startsWith("/api/v1/auth/")
						|| entry.getKey().startsWith("/api/v1/accounts") || entry.getKey().equals("/api/v1/customers"))
				.forEach(path -> path.getValue().properties()
						.forEach(operation -> ids.add(operation.getValue().path("operationId").asString())));
		assertThat(ids).containsExactlyInAnyOrder("registerCustomer", "signIn", "currentAccount", "changePassword",
				"refreshAccess", "signOut", "listAccounts", "createInternalAccount", "getAccount", "updateAccount",
				"setAccountLock", "resetAccountPassword", "listCustomers");
		var content = api.at("/paths/~1api~1v1~1auth~1registrations/post/responses/201/content");
		assertThat(content.properties()).isNotEmpty();
		content.properties().forEach(media -> assertThat(media.getValue().path("schema").path("$ref").asString())
				.isEqualTo("#/components/schemas/LoginTokens"));
	}


	@Test
	void allOperationsHaveUniqueIdsRulesRolesAndNotImplementedResponse() {
		Set<String> operationIds = new HashSet<>();
		Set<String> useCases = new HashSet<>();
		Pattern uc = Pattern.compile("UC-(?:TK|DM|DT|HD|NS|VH|KHO|CS|BC)-\\d{2}");
		api.path("paths").properties().forEach(path -> path.getValue().properties().forEach(entry -> {
			JsonNode operation = entry.getValue();
			assertThat(operation.path("operationId").asString()).isNotBlank();
			assertThat(operationIds.add(operation.path("operationId").asString())).isTrue();
			assertThat(operation.path("x-business-rules").asString()).isNotBlank();
			assertThat(operation.has("x-roles")).isTrue();
			assertThat(operation.path("responses").has("501")).isTrue();
			assertThat(operation.path("responses").has("500")).isTrue();
			assertThat(operation.path("responses").properties().stream()
					.anyMatch(response -> response.getKey().startsWith("2"))).isTrue();
			uc.matcher(operation.path("x-business-rules").asString()).results()
					.forEach(match -> useCases.add(match.group()));
		}));
		assertThat(useCases).containsExactlyInAnyOrder("UC-TK-01", "UC-TK-02", "UC-TK-03", "UC-DM-01", "UC-DM-02",
				"UC-DM-03", "UC-DM-04", "UC-DM-05", "UC-DM-07", "UC-DT-01", "UC-DT-02", "UC-DT-03", "UC-DT-04",
				"UC-DT-05", "UC-DT-06", "UC-HD-01", "UC-HD-02", "UC-HD-03", "UC-HD-04", "UC-HD-05", "UC-HD-06",
				"UC-HD-07", "UC-HD-08", "UC-NS-01", "UC-NS-02", "UC-VH-01", "UC-KHO-01", "UC-KHO-02", "UC-KHO-03",
				"UC-KHO-04", "UC-KHO-05", "UC-KHO-06", "UC-KHO-07", "UC-KHO-08", "UC-CS-01", "UC-BC-01", "UC-BC-02",
				"UC-BC-03");
		assertThat(operationIds.size()).isGreaterThan(100);
	}


	@Test
	void everyInternalSchemaReferenceResolves() {
		verifyReferences(api);
	}


	private void verifyReferences(JsonNode node) {
		if (node.has("$ref")) {
			String reference = node.path("$ref").asString();
			assertThat(reference).startsWith("#/");
			assertThat(api.at(reference.substring(1)).isMissingNode()).as(reference).isFalse();
		}
		node.forEach(this::verifyReferences);
	}


	@Test
	void documentationIsEnglishAndOmitsSpecificationIds() {
		verifyDocumentation(api);
	}


	private void verifyDocumentation(JsonNode node) {
		node.properties().forEach(entry -> {
			if ((entry.getKey().equals("summary") || entry.getKey().equals("description"))
					&& entry.getValue().isString()) {
				assertThat(entry.getValue().asString()).doesNotContainPattern("[\\p{L}&&[^a-zA-Z]]")
						.doesNotContainPattern("UC-[A-Z]+-\\d{2}|\\b(?:BR|TS)\\d{2}\\b");
			}
		});
		node.forEach(this::verifyDocumentation);
	}


	@Test
	void paginationIsFlattenedAndHasNoRequestBody() {
		JsonNode list = api.at("/paths/~1api~1v1~1orders/get");
		Set<String> names = new HashSet<>();
		list.path("parameters").forEach(parameter -> names.add(parameter.path("name").asString()));
		assertThat(names).contains("page", "size", "sort", "status", "mealFrom", "mealTo", "customerId");
		assertThat(list.has("requestBody")).isFalse();
		assertThat(list.path("responses").has("200")).isTrue();
		assertThat(api.path("components").path("schemas").has("PageResponseOrderSummary")).isTrue();
	}


	@Test
	void equipmentDraftCancellationAndCountingSnapshotsAreExposed() throws Exception {
		JsonNode cancellation = api.at("/paths/~1api~1v1~1equipment-issues~1{issueId}~1cancellation/post");
		assertThat(cancellation.path("x-roles").toString()).contains("STOREKEEPER", "BRANCH_MANAGER");
		assertThat(cancellation.path("description").asString()).contains("DRAFT", "CANCELLED", "409");
		assertThat(cancellation.path("parameters").toString()).contains("Idempotency-Key");
		assertThat(api.at("/components/schemas/IssueLineView/properties").has("compensationUnitPriceSnapshot"))
				.isTrue();
		mvc.perform(post("/api/v1/equipment-issues/00000000-0000-0000-0000-000000000001/cancellation")
				.header("Idempotency-Key", "00000000-0000-0000-0000-000000000002"))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void foodCostSuggestionIsReadOnlyAndRequiresManagerAcceptance() throws Exception {
		JsonNode suggestion = api.at("/paths/~1api~1v1~1inventory-periods~1{month}~1target-food-cost-suggestion/get");
		assertThat(suggestion.path("x-roles").toString()).contains("BRANCH_MANAGER").doesNotContain("ACCOUNTANT");
		assertThat(suggestion.path("description").asString()).contains("does not update", "null");
		assertThat(suggestion.path("description").asString()).contains("effective immediately", "outdated")
				.doesNotContain("pending specification review");
		JsonNode properties = api.at("/components/schemas/TargetFoodCostSuggestionView/properties");
		assertThat(properties.has("sourceMonth")).isTrue();
		assertThat(properties.has("suggestedForMonth")).isTrue();
		assertThat(properties.has("currentTargetFoodCost")).isTrue();
		assertThat(properties.has("suggestedTargetFoodCost")).isTrue();
		mvc.perform(get("/api/v1/inventory-periods/2026-11/target-food-cost-suggestion"))
				.andExpect(status().isNotImplemented());
	}


	@Test
	void cancellationDocumentsWithdrawalAndServiceBoundaries() {
		String request = api.at("/paths/~1api~1v1~1orders~1{orderId}~1cancellation-requests/post/description")
				.asString();
		assertThat(request).contains("PENDING", "without a contract", "free", "service has begun");
		assertThat(api.at("/paths/~1api~1v1~1cancellation-requests~1{requestId}~1confirmation/post/description")
				.asString()).contains("not staff approval", "CANCELLED", "service has begun");
	}


	@Test
	void domainAndDraftBoundariesAreVisible() {
		JsonNode schemas = api.path("components").path("schemas");
		assertThat(schemas.path("MealInput").path("properties").path("eventType").path("type").asString())
				.isEqualTo("string");
		assertThat(schemas.path("MealInput").path("properties").path("eventType").has("enum")).isFalse();
		assertThat(schemas.path("ContractStatus").path("enum").toString())
				.contains("AWAITING_CONFIRMATION_AND_DEPOSIT");
		var webhook = api.at("/paths/~1api~1v1~1payment-notifications/post");
		assertThat(webhook.path("summary").asString()).contains("SePay");
		assertThat(webhook.path("description").asString()).contains("Apikey", "Test mode");
		assertThat(webhook.path("responses").has("200")).isTrue();
		assertThat(schemas.path("PaymentNotification").path("properties").has("succeeded")).isFalse();
		assertThat(schemas.path("PaymentNotification").path("properties").has("transferAmount")).isTrue();
		assertThat(api.at("/paths/~1api~1v1~1attachments/post/description").asString()).contains("public bucket");
		assertThat(api.at("/paths/~1api~1v1~1orders/post/x-owner-scope").asBoolean()).isTrue();
		assertThat(api.at("/paths/~1api~1v1~1orders~1on-behalf/post/x-roles").toString()).contains("BRANCH_MANAGER",
				"CONSULTANT");
	}
}
