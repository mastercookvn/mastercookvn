package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.SePayGatewayDtos.*;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Lazy
@Component
@EnableConfigurationProperties(SePayGatewayConfiguration.class)
public class SePayGatewayCheckout {
	private final SePayGatewayConfiguration configuration;

	public SePayGatewayCheckout(SePayGatewayConfiguration configuration) {
		this.configuration = configuration;
	}


	public boolean enabled() {
		return configuration.enabled();
	}


	public void requireConfiguration() {
		if (!enabled() || !configuration.demoOnly()
				|| java.util.stream.Stream.of(configuration.merchantId(), configuration.secretKey(),
						configuration.ipnSecret(), configuration.frontendBaseUrl())
						.anyMatch(value -> value == null || value.isBlank())
				|| !configuration.secretKey().startsWith("spsk_test_")) {
			throw new IllegalStateException("SePay sandbox requires demo-only mode and sandbox credentials");
		}
		requireFrontendOrigin();
	}


	private void requireFrontendOrigin() {
		var base = URI.create(configuration.frontendBaseUrl());
		if (!"https".equals(base.getScheme()) || base.getHost() == null || base.getUserInfo() != null
				|| base.getQuery() != null || base.getFragment() != null
				|| !(base.getPath().isEmpty() || "/".equals(base.getPath()))) {
			throw new IllegalStateException("SePay sandbox requires a public HTTPS frontend origin");
		}
	}


	public String reference(UUID request) {
		return "MCSB" + request.toString().replace("-", "");
	}


	public CheckoutForm create(UUID request, BigDecimal amount) {
		requireConfiguration();
		if (amount == null || amount.signum() <= 0) {
			throw new PaymentValidationException("Số tiền thanh toán không hợp lệ.");
		}
		var fields = new ArrayList<CheckoutField>();
		fields.add(new CheckoutField("order_amount", amount.toBigIntegerExact().toString()));
		fields.add(new CheckoutField("merchant", configuration.merchantId()));
		fields.add(new CheckoutField("currency", "VND"));
		fields.add(new CheckoutField("operation", "PURCHASE"));
		fields.add(new CheckoutField("order_description", "Thanh toan " + reference(request)));
		fields.add(new CheckoutField("order_invoice_number", reference(request)));
		for (var outcome : List.of("success", "error", "cancel")) {
			var base = configuration.frontendBaseUrl().replaceAll("/$", "");
			fields.add(new CheckoutField(outcome + "_url",
					base + "/payment-return?requestId=" + request + "&outcome=" + outcome));
		}
		var signed = fields.stream().map(field -> field.name() + "=" + field.value())
				.collect(java.util.stream.Collectors.joining(","));
		fields.add(new CheckoutField("lang", "vi"));
		fields.add(new CheckoutField("signature", sign(signed)));
		return new CheckoutForm("https://pay-sandbox.sepay.vn/v1/checkout/init", List.copyOf(fields));
	}


	private String sign(String value) {
		try {
			var mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(configuration.secretKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return Base64.getEncoder().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException failure) {
			throw new IllegalStateException("Cannot sign SePay sandbox checkout", failure);
		}
	}
}
