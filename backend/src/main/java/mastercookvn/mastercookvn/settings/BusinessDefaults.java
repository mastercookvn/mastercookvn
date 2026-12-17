package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.business-defaults")
public record BusinessDefaults(@NotNull @Positive BigDecimal targetFoodCost,
		@NotNull @Positive BigDecimal moneyRoundingUnit, @NotNull @PositiveOrZero BigDecimal taxRate) {
	public BusinessDefaults {
		taxRate = taxRate == null ? BigDecimal.ZERO : taxRate;
	}
}
