package mastercookvn.mastercookvn.payments;

import static mastercookvn.mastercookvn.payments.SePayGatewayDtos.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import mastercookvn.mastercookvn.application.BusinessClock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.security.authentication.BadCredentialsException;

@Lazy
@Component
public class SePayGatewayVerifier {
	private static final Logger log = LoggerFactory.getLogger(SePayGatewayVerifier.class);

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
			.withResolverStyle(ResolverStyle.STRICT);

	private final SePayGatewayConfiguration configuration;

	public SePayGatewayVerifier(SePayGatewayConfiguration configuration) {
		this.configuration = configuration;
	}


	public VerifiedGatewayPayment verify(String secret, GatewayNotification input) {
		new SePayGatewayCheckout(configuration).requireConfiguration();
		if (secret == null || !MessageDigest.isEqual(configuration.ipnSecret().getBytes(StandardCharsets.UTF_8),
				secret.getBytes(StandardCharsets.UTF_8))) {
			throw new BadCredentialsException("Thông báo thanh toán không được xác thực.");
		}
		validateNotification(input);
		var order = input.order();
		var transaction = input.transaction();
		validateOrder(order);
		validateTransaction(transaction);
		if (order.order_amount().compareTo(transaction.transaction_amount()) != 0) {
			log.warn(
					"SePay Sandbox IPN amount mismatch: order.id={} transaction.id={} order_amount={} transaction_amount={}",
					order.id(), transaction.id(), order.order_amount(), transaction.transaction_amount());
			throw new PaymentValidationException("Số tiền đơn hàng và giao dịch không khớp.");
		}
		try {
			var occurredAt = LocalDateTime.parse(transaction.transaction_date(), DATE).atZone(BusinessClock.ZONE)
					.toOffsetDateTime();
			return VerifiedGatewayPayment.builder().invoice(order.order_invoice_number()).orderId(order.id())
					.orderCode(order.order_id()).transactionId(transaction.id())
					.transactionCode(transaction.transaction_id()).amount(order.order_amount()).occurredAt(occurredAt)
					.build();
		} catch (java.time.DateTimeException failure) {
			throw new PaymentValidationException("Ngày giao dịch SePay không hợp lệ.");
		}
	}


	private void validateNotification(GatewayNotification input) {
		if (input == null || input.timestamp() == null || input.timestamp() <= 0
				|| !"ORDER_PAID".equals(input.notification_type()) || input.order() == null
				|| input.transaction() == null) {
			throw new PaymentValidationException("Thông báo không phải thanh toán thành công.");
		}
	}


	private void validateOrder(GatewayOrder order) {
		if (order.id() == null || !present(order.order_id()) || !present(order.order_invoice_number())
				|| !"CAPTURED".equals(order.order_status()) || !"VND".equals(order.order_currency())
				|| !validAmount(order.order_amount())) {
			throw new PaymentValidationException("Đơn hàng SePay không hợp lệ.");
		}
	}


	private void validateTransaction(GatewayTransaction transaction) {
		if (transaction.id() == null || !present(transaction.transaction_id())
				|| !present(transaction.transaction_date()) || !"PAYMENT".equals(transaction.transaction_type())
				|| !"APPROVED".equals(transaction.transaction_status())
				|| !"VND".equals(transaction.transaction_currency())
				|| !validAmount(transaction.transaction_amount())) {
			throw new PaymentValidationException("Giao dịch SePay không hợp lệ.");
		}
	}


	private boolean present(String value) {
		return value != null && !value.isBlank() && value.length() <= 200;
	}


	private boolean validAmount(java.math.BigDecimal amount) {
		return amount != null && amount.signum() > 0 && amount.stripTrailingZeros().scale() <= 0
				&& amount.compareTo(new java.math.BigDecimal("999999999999999")) <= 0;
	}
}
