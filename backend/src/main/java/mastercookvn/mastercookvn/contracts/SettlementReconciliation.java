package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class SettlementReconciliation {
	private final SettlementBalances balances;

	private final SettlementRecords records;

	private final ContractTerminalState terminal;

	private final EntityManager entities;

	public SettlementReconciliation(SettlementBalances balances, SettlementRecords records,
			ContractTerminalState terminal, EntityManager entities) {
		this.balances = balances;
		this.records = records;
		this.terminal = terminal;
		this.entities = entities;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void contract(UUID contract) {
		entities.flush();
		var ids = entities
				.createQuery("select m.id from Meal m where m.order.id = "
						+ "(select c.order.id from Contract c where c.id = :id) order by m.id", UUID.class)
				.setParameter("id", contract).getResultList();
		ids.forEach(this::reconcileMeal);
		terminal.reconcile(contract);
	}


	public ContractDtos.SettlementView view(UUID meal) {
		entities.flush();
		reconcileMeal(meal);
		return balances.view(meal);
	}


	public void close(UUID meal) {
		var value = view(meal);
		if (value.closed()) {
			return;
		}
		String status = status(meal);
		if (!status.equals("AWAITING_SETTLEMENT") && !status.equals("COMPLETED") && !status.equals("CANCELLED")) {
			throw new BookingConflictException("Bữa chưa sẵn sàng quyết toán.");
		}
		if (value.balance().signum() != 0 || !value.equipmentCountComplete()) {
			throw new BookingConflictException("Chưa cân bằng tiền hoặc chưa kiểm đếm đủ dụng cụ.");
		}
		records.transition(value, true, "Kế toán đóng quyết toán đã cân bằng.");
	}


	private void reconcileMeal(UUID meal) {
		var value = balances.view(meal);
		records.save(value);
		boolean balanced = value.balance().signum() == 0 && value.equipmentCountComplete();
		if (value.closed() && !balanced) {
			records.transition(value, false, "Nghĩa vụ hoặc giao dịch thay đổi sau khi đóng.");
		} else if (!value.closed() && balanced && status(meal).equals("CANCELLED")) {
			records.transition(value, true, "Tự đóng nghĩa vụ sau hủy đã cân bằng.");
		}
	}


	private String status(UUID meal) {
		return entities.createQuery("select m.status from Meal m where m.id = :id").setParameter("id", meal)
				.getSingleResult().toString();
	}
}
