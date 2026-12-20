package mastercookvn.mastercookvn.contracts;

import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class ContractTerminalState {
	private final JdbcTemplate jdbc;

	public ContractTerminalState(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	public void reconcile(UUID contract) {
		jdbc.update("""
				update contracts c set status = case
				  when not exists(select 1 from meals m where m.order_id = c.order_id and m.status <> 'CANCELLED')
				    then 'CANCELLED'
				  when not exists(select 1 from meals m left join meal_settlements s on s.meal_id = m.id
				    where m.order_id = c.order_id and
				    (m.status not in ('COMPLETED','CANCELLED') or s.status is distinct from 'CLOSED'))
				    then 'COMPLETED'
				  when c.status = 'COMPLETED' then 'ACTIVE'
				  else c.status end
				where c.id = ?
				""", contract);
	}
}
