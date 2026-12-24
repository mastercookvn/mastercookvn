package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.ContractStatus;
import mastercookvn.mastercookvn.booking.Order;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsView;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class ContractContent {
	private final JsonMapper json;

	public ContractContent(JsonMapper json) {
		this.json = json;
	}


	public ContractView view(Order order, Payload payload, OffsetDateTime now) {
		now = now.withOffsetSameInstant(java.time.ZoneOffset.UTC);
		var total = payload.meals().stream().map(meal -> meal.price().total()).reduce(BigDecimal.ZERO, BigDecimal::add);
		var policy = payload.settings().values();
		return ContractView.builder().orderId(order.getId()).customerId(order.getCustomer().getId())
				.status(ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT)
				.contentVersion(digest(json.writeValueAsString(payload))).termsSnapshot(payload.terms())
				.issuedMeals(payload.meals()).originalTotalValue(total).currentTotalValue(total)
				.requiredDeposit(total.multiply(policy.minimumDepositRate()).setScale(0, RoundingMode.CEILING))
				.issuedAt(now).quotationValidUntil(now.plusDays(policy.quotationValidityDays()))
				.depositDeadline(now.plusHours(policy.temporaryHoldHours())).paid(BigDecimal.ZERO)
				.refunded(BigDecimal.ZERO).balance(total).customerAddress(payload.customerAddress())
				.policySnapshot(policy).build();
	}


	public String encode(ContractView view, Payload payload) {
		return json.writeValueAsString(new Snapshot(payload, view));
	}


	public ContractView decode(String content) {
		return json.readValue(content, Snapshot.class).view();
	}


	public Payload payload(String content) {
		return json.readValue(content, Snapshot.class).payload();
	}


	public String fingerprint(UUID order, IssueContractInput input) {
		return digest(order + ":" + json.writeValueAsString(input));
	}


	private static String digest(String value) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}

	public record Payload(String customerName, String customerPhone, String customerAddress, String terms,
			BusinessSettingsView settings, List<ContractMealSnapshot> meals) {
	}

	public record Snapshot(Payload payload, ContractView view) {
	}
}
