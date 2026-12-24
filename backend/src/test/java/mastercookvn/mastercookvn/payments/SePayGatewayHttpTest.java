package mastercookvn.mastercookvn.payments;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import mastercookvn.mastercookvn.api.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SePayGatewayHttpTest {
	@Test
	void gatewayUsesSecretHeaderAndNativePayloadWithoutCustomerBearer() throws Exception {
		var recorder = mock(SePayGatewayRecorder.class);
		var notifications = new SePayGatewayNotifications(
				new SePayGatewayVerifier(SePayGatewayCheckoutTest.configuration()), recorder);
		@SuppressWarnings("unchecked")
		ObjectProvider<SePayGatewayNotifications> provider = mock(ObjectProvider.class);
		when(provider.getIfAvailable()).thenReturn(notifications);
		var mvc = MockMvcBuilders.standaloneSetup(new SePayGatewayController(provider))
				.setControllerAdvice(new ApiExceptionHandler()).build();
		for (String secret : new String[]{"wrong", ""}) {
			mvc.perform(post("/api/v1/payments/sepay/sandbox/ipn").header("X-Secret-Key", secret)
					.contentType(MediaType.APPLICATION_JSON).content(SePayGatewayVerifierTest.body()))
					.andExpect(status().isUnauthorized());
		}
		verifyNoInteractions(recorder);
		mvc.perform(post("/api/v1/payments/sepay/sandbox/ipn").header("X-Secret-Key", "ipn-fixture")
				.contentType(MediaType.APPLICATION_JSON).content(SePayGatewayVerifierTest.body()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
		verify(recorder).record(argThat(event -> event.transactionCode().equals("68da43da2d9de")));
	}


	@Test
	void databaseFailureIsNotAcknowledged() throws Exception {
		var recorder = mock(SePayGatewayRecorder.class);
		doThrow(new org.springframework.dao.DataAccessResourceFailureException("fixture database unavailable"))
				.when(recorder).record(any());
		@SuppressWarnings("unchecked")
		ObjectProvider<SePayGatewayNotifications> provider = mock(ObjectProvider.class);
		when(provider.getIfAvailable()).thenReturn(new SePayGatewayNotifications(
				new SePayGatewayVerifier(SePayGatewayCheckoutTest.configuration()), recorder));
		var mvc = MockMvcBuilders.standaloneSetup(new SePayGatewayController(provider))
				.setControllerAdvice(new ApiExceptionHandler()).build();
		mvc.perform(post("/api/v1/payments/sepay/sandbox/ipn").header("X-Secret-Key", "ipn-fixture")
				.contentType(MediaType.APPLICATION_JSON).content(SePayGatewayVerifierTest.body()))
				.andExpect(status().isInternalServerError());
	}
}
