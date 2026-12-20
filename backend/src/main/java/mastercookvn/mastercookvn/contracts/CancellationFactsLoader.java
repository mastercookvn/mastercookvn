package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.booking.Meal;
import mastercookvn.mastercookvn.payments.PaymentAllocationPolicy;
import mastercookvn.mastercookvn.settings.SettingsDtos.BusinessSettingsView;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Lazy
@Component
@Profile("!api-review")
public class CancellationFactsLoader {
	private final EntityManager entities;

	private final JdbcTemplate jdbc;

	private final PaymentAllocationPolicy payments;

	public CancellationFactsLoader(EntityManager entities, JdbcTemplate jdbc, PaymentAllocationPolicy payments) {
		this.entities = entities;
		this.jdbc = jdbc;
		this.payments = payments;
	}


	public Contract contract(UUID order) {
		return entities.createQuery("select c from Contract c where c.order.id = :order", Contract.class)
				.setParameter("order", order).getResultStream().findFirst().orElse(null);
	}


	public List<Meal> meals(UUID order) {
		return entities.createQuery("select m from Meal m where m.order.id = :order order by m.id", Meal.class)
				.setParameter("order", order).getResultList();
	}


	public State state(Meal meal, BusinessSettingsView settings) {
		BigDecimal value = jdbc.queryForObject("select total from meal_prices where meal_id = ?", BigDecimal.class,
				meal.getId());
		var required = value.multiply(settings.values().minimumDepositRate()).setScale(0, RoundingMode.HALF_UP);
		var ledger = jdbc.queryForList("""
				select t.id,t.type,t.status,a.amount from payment_allocations a
				join payment_transactions t on t.id = a.transaction_id where a.meal_id = ? order by t.id
				""", meal.getId()).toString();
		return State.builder().mealId(meal.getId()).startsAt(meal.getStartsAt()).status(meal.getStatus().name())
				.currentValue(value.stripTrailingZeros()).requiredDeposit(required.stripTrailingZeros())
				.paid(payments.received(meal.getId()).stripTrailingZeros()).ledger(ledger).build();
	}

	@Builder
	public record State(UUID mealId, OffsetDateTime startsAt, String status, BigDecimal currentValue,
			BigDecimal requiredDeposit, BigDecimal paid, String ledger) {
	}
}
