package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.UUID;
import java.util.regex.Pattern;
import jakarta.validation.Validator;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.payments.PaymentDtos.PaymentNotification;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
@EnableConfigurationProperties(SePayConfiguration.class)
public class SePayPaymentProvider implements PaymentProvider {
	private static final String REFERENCE_PREFIX = "MTC";

	private static final Pattern CODE = Pattern.compile(REFERENCE_PREFIX + "[A-Za-z0-9]{25}");

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
			.withResolverStyle(ResolverStyle.STRICT);

	private final SePayConfiguration configuration;

	private final Validator validator;

	public SePayPaymentProvider(SePayConfiguration configuration, Validator validator) {
		this.configuration = configuration;
		this.validator = validator;
	}


	@Override
	public ProviderRequest create(UUID id, BigDecimal amount) {
		requireConfiguration();
		var encoded = new BigInteger(id.toString().replace("-", ""), 16).toString(36)
				.toUpperCase(java.util.Locale.ROOT);
		var reference = REFERENCE_PREFIX + "0".repeat(25 - encoded.length()) + encoded;
		var qr = "https://vietqr.app/img?acc=" + escape(configuration.accountNumber()) + "&bank="
				+ escape(configuration.bank()) + "&amount=" + amount.toBigIntegerExact() + "&des=" + reference;
		return new ProviderRequest(reference, qr);
	}


	@Override
	public VerifiedPayment verify(String authorization, PaymentNotification notification) {
		requireConfiguration();
		authenticate(authorization);
		validateNotification(notification);
		var code = paymentCode(notification);
		try {
			return new VerifiedPayment(notification.id(), code.toUpperCase(java.util.Locale.ROOT),
					notification.transferAmount(), notification.referenceCode(), LocalDateTime
							.parse(notification.transactionDate(), DATE).atZone(BusinessClock.ZONE).toOffsetDateTime());
		} catch (java.time.DateTimeException failure) {
			throw new PaymentValidationException("Ngày giao dịch SePay không hợp lệ.");
		}
	}


	private void authenticate(String authorization) {
		var expected = ("Apikey " + configuration.webhookApiKey()).getBytes(StandardCharsets.UTF_8);
		if (authorization == null || !MessageDigest.isEqual(expected, authorization.getBytes(StandardCharsets.UTF_8))) {
			throw new BadCredentialsException("Thông báo thanh toán không được xác thực.");
		}
	}


	private void validateNotification(PaymentNotification notification) {
		if (notification == null || !validator.validate(notification).isEmpty()) {
			throw new PaymentValidationException("Thông báo SePay không hợp lệ.");
		}
		if (!configuration.accountNumber().equals(notification.accountNumber())
				|| !"in".equals(notification.transferType())) {
			throw new PaymentValidationException("Thông báo không phải khoản thu vào tài khoản đã cấu hình.");
		}
	}


	private static String paymentCode(PaymentNotification notification) {
		var code = notification.code();
		if (code == null || code.isBlank()) {
			var matcher = CODE.matcher(notification.content() == null ? "" : notification.content());
			code = matcher.find() ? matcher.group() : "";
		}
		if (!CODE.matcher(code).matches() || notification.referenceCode() == null
				|| notification.referenceCode().isBlank()) {
			throw new PaymentValidationException("Thông báo thiếu mã yêu cầu hoặc mã giao dịch ngân hàng.");
		}
		return code;
	}


	private void requireConfiguration() {
		if (java.util.stream.Stream
				.of(configuration.accountNumber(), configuration.bank(), configuration.webhookApiKey())
				.anyMatch(value -> value == null || value.isBlank())) {
			throw new IllegalStateException("SePay local configuration is incomplete");
		}
	}


	private static String escape(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
