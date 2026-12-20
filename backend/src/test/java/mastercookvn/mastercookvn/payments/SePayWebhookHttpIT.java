package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.PaymentDtos.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractWorkflowFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {"app.sepay.account-number=123456789", "app.sepay.bank=MBBank",
		"app.sepay.webhook-api-key=local-test-only-sepay-key-not-a-real-secret",
		"app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="})
@AutoConfigureMockMvc
@ActiveProfiles({"api", "integration-test"})
class SePayWebhookHttpIT extends ContractWorkflowFixture {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private JsonMapper json;

	@Test
	void nativeWebhookUsesProviderAuthenticationWithoutCustomerBearer() throws Exception {
		role("CUSTOMER");
		var request = payments.online(issued.id(), UUID.randomUUID(),
				new OnlinePaymentInput(new BigDecimal("100000"), null, null));
		SecurityContextHolder.clearContext();
		var event = new PaymentNotification(901L, "MBBank", "2027-01-02 01:00:00", "123456789",
				request.providerReference(), request.providerReference(), "in", new BigDecimal("100000"),
				"BANK-HTTP-901", BigDecimal.ZERO, null, "Native webhook");
		var body = json.writeValueAsString(event);
		mvc.perform(post("/api/v1/payment-notifications").contentType(MediaType.APPLICATION_JSON)
				.header("Authorization", "Apikey forged").content(body)).andExpect(status().isUnauthorized());
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
		for (int index = 0; index < 2; index++) {
			mvc.perform(post("/api/v1/payment-notifications").contentType(MediaType.APPLICATION_JSON)
					.header("Authorization", "Apikey local-test-only-sepay-key-not-a-real-secret").content(body))
					.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
		}
		assertThat(jdbc.queryForObject("select sum(amount) from payment_transactions where contract_id = ?",
				BigDecimal.class, issued.id())).isEqualByComparingTo("100000");
	}


	@Test
	void draftSuccessBooleanCannotCreateARealPayment() throws Exception {
		SecurityContextHolder.clearContext();
		mvc.perform(post("/api/v1/payment-notifications").contentType(MediaType.APPLICATION_JSON)
				.header("Authorization", "Apikey local-test-only-sepay-key-not-a-real-secret")
				.content("{\"succeeded\":true,\"amount\":100000}")).andExpect(status().isBadRequest());
		assertThat(jdbc.queryForObject("select count(*) from payment_transactions where contract_id = ?", Integer.class,
				issued.id())).isZero();
	}
}
