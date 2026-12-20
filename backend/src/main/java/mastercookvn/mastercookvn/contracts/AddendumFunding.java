package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.payments.PaymentAllocationPolicy;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class AddendumFunding {
	private final JdbcTemplate jdbc;

	private final PaymentAllocationPolicy payments;

	private final BusinessClock clock;

	private final AddendumPricing pricing;

	public AddendumFunding(JdbcTemplate jdbc, PaymentAllocationPolicy payments, BusinessClock clock,
			AddendumPricing pricing) {
		this.jdbc = jdbc;
		this.payments = payments;
		this.clock = clock;
		this.pricing = pricing;
	}


	public List<UUID> pending(UUID contract) {
		return jdbc.queryForList("""
				select id from addenda where contract_id = ? and status in ('PENDING','AWAITING_EXTRA_DEPOSIT')
				order by id for update
				""", UUID.class, contract);
	}


	public boolean sufficient(ContractDtos.AddendumView value) {
		if (value.extraDeposit().signum() == 0) {
			return true;
		}
		var floor = jdbc.queryForObject("select funding_floor from addendum_versions where addendum_id = ?",
				BigDecimal.class, value.id());
		return payments.received(value.mealId()).compareTo(floor) >= 0;
	}


	public void awaiting(UUID id) {
		jdbc.update("update addenda set status = 'AWAITING_EXTRA_DEPOSIT' where id = ?", id);
	}


	public void applied(UUID id) {
		jdbc.update("update addenda set status = 'APPLIED' where id = ?", id);
		jdbc.update("update addendum_versions set applied_at = ?, application_issue = null where addendum_id = ?",
				clock.now(), id);
	}


	public void blocked(UUID id, String reason) {
		jdbc.update("update addendum_versions set application_issue = ? where addendum_id = ?", reason, id);
		org.slf4j.LoggerFactory.getLogger(AddendumFunding.class).warn("Addendum {} remains unapplied: {}", id, reason);
	}


	public String deadlineIssue(Contract contract, mastercookvn.mastercookvn.booking.Meal meal,
			ContractDtos.AddendumView value) {
		return pricing.applicationIssue(contract, meal, value);
	}
}
