package mastercookvn.mastercookvn.payments;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.sepay")
public record SePayConfiguration(String accountNumber, String bank, String webhookApiKey) {
}
