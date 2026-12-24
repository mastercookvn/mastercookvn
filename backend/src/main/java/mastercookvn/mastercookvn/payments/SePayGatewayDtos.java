package mastercookvn.mastercookvn.payments;

import java.util.List;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

public final class SePayGatewayDtos {
	private SePayGatewayDtos() {
	}

	public record CheckoutField(String name, String value) {
	}

	public record CheckoutForm(String action, List<CheckoutField> fields) {
	}

	public enum PaymentChannel {
		LEGACY_BANK_TRANSFER, SEPAY_SANDBOX
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record GatewayNotification(Long timestamp, String notification_type, GatewayOrder order,
			GatewayTransaction transaction) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record GatewayOrder(UUID id, String order_id, String order_status, String order_currency,
			BigDecimal order_amount, String order_invoice_number) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record GatewayTransaction(UUID id, String transaction_id, String transaction_type, String transaction_date,
			String transaction_status, BigDecimal transaction_amount, String transaction_currency) {
	}

	@Builder(toBuilder = true)
	public record VerifiedGatewayPayment(String invoice, UUID orderId, String orderCode, UUID transactionId,
			String transactionCode, BigDecimal amount, OffsetDateTime occurredAt) {
	}
}
