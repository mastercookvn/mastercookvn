package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import mastercookvn.mastercookvn.persistence.DomainTypes.ContractStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class ContractActivation {
	private final ContractWorkflowRecords records;

	private final JdbcTemplate jdbc;

	private final BusinessClock clock;

	private final mastercookvn.mastercookvn.payments.PaymentAllocationPolicy allocationPolicy;

	public ContractActivation(ContractWorkflowRecords records, JdbcTemplate jdbc, BusinessClock clock,
			mastercookvn.mastercookvn.payments.PaymentAllocationPolicy allocationPolicy) {
		this.records = records;
		this.jdbc = jdbc;
		this.clock = clock;
		this.allocationPolicy = allocationPolicy;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void activateIfEligible(UUID id) {
		var contract = records.lock(id);
		if (contract.getStatus() != ContractStatus.AWAITING_CONFIRMATION_AND_DEPOSIT
				|| !contract.getDepositDeadline().isAfter(clock.now())) {
			return;
		}
		Integer confirmed = jdbc.queryForObject("select count(*) from document_confirmations where contract_id = ?",
				Integer.class, id);
		BigDecimal paid = jdbc.queryForObject("""
				select coalesce(sum(case when type = 'PAYMENT' then amount else -amount end),0)
				from payment_transactions where contract_id = ? and status = 'SUCCEEDED'
				""", BigDecimal.class, id);
		if (confirmed == 0 || paid.compareTo(contract.getRequiredDeposit()) < 0
				|| !allocationPolicy.depositsCovered(contract)) {
			return;
		}
		contract.setStatus(ContractStatus.ACTIVE);
		jdbc.update("""
				update equipment_reservations set status = 'CONFIRMED', temporary_expires_at = null
				where meal_id in (select id from meals where order_id = ?) and status = 'TEMPORARY'
				""", contract.getOrder().getId());
		jdbc.update("""
				update staff_capacity_reservations set status = 'CONFIRMED', temporary_expires_at = null
				where contract_id = ? and status = 'TEMPORARY'
				""", id);
		jdbc.update("""
				update meals set status = 'CONFIRMED', status_updated_at = ?
				where order_id = ? and status = 'PLANNED'
				""", clock.now(), contract.getOrder().getId());
	}
}
