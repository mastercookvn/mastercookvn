package mastercookvn.mastercookvn.payments;

import java.math.BigDecimal;
import java.util.UUID;
import mastercookvn.mastercookvn.contracts.ContractDtos.AddendumMealContent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class MealObligations {
	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	public MealObligations(JdbcTemplate jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}


	public BigDecimal current(UUID meal) {
		return jdbc.queryForObject("select total from meal_prices where meal_id = ?", BigDecimal.class, meal);
	}


	public BigDecimal receivable(UUID meal) {
		var result = current(meal);
		for (var content : jdbc.queryForList("""
				select content_after from addenda where meal_id = ? and status in ('PENDING','AWAITING_EXTRA_DEPOSIT')
				""", String.class, meal)) {
			result = result.max(json.readValue(content, AddendumMealContent.class).price().total());
		}
		return result;
	}


	public BigDecimal required(UUID meal, BigDecimal original) {
		BigDecimal extra = jdbc.queryForObject("""
				select coalesce(sum(extra_deposit),0) from addenda where meal_id = ? and status = 'APPLIED'
				""", BigDecimal.class, meal);
		var result = original.add(extra);
		for (var floor : jdbc.queryForList("""
				select v.funding_floor from addenda a join addendum_versions v on v.addendum_id = a.id
				where a.meal_id = ? and a.status in ('PENDING','AWAITING_EXTRA_DEPOSIT') and a.extra_deposit > 0
				""", BigDecimal.class, meal)) {
			result = result.max(floor);
		}
		return result;
	}
}
