package mastercookvn.mastercookvn.booking;

import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Lazy
@Component
@Profile("!api-review")
public class ResourceCapacityGuard {
	private final JdbcTemplate jdbc;

	public ResourceCapacityGuard(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}


	@Transactional(propagation = Propagation.MANDATORY)
	public void lock() {
		jdbc.queryForObject("select id from resource_capacity_guard where id = 1 for update", Integer.class);
	}
}
