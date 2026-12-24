package mastercookvn.mastercookvn.payments;

import lombok.Builder;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Builder(toBuilder = true)
@ConfigurationProperties("app.sepay.gateway")
public record SePayGatewayConfiguration(boolean enabled, boolean demoOnly, String merchantId, String secretKey,
		String ipnSecret, String frontendBaseUrl) {
	@Override
	public String toString() {
		return "SePayGatewayConfiguration[enabled=" + enabled + ", demoOnly=" + demoOnly + "]";
	}
}
