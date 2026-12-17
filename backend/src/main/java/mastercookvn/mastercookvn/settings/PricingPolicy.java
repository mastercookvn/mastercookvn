package mastercookvn.mastercookvn.settings;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class PricingPolicy {
	@Column(name = "target_food_cost", precision = 18, scale = 8)
	private BigDecimal targetFoodCost;

	@Column(name = "tax_rate", precision = 18, scale = 8)
	private BigDecimal taxRate;

	@Column(name = "recommended_dish_count")
	private int recommendedDishCount;

	@Column(name = "free_delivery_radius_km", precision = 24, scale = 6)
	private BigDecimal freeDeliveryRadiusKm;

	@Column(name = "delivery_fee_per_km", precision = 24, scale = 0)
	private BigDecimal deliveryFeePerKm;

	@Column(name = "reference_radius_km", precision = 24, scale = 6)
	private BigDecimal referenceRadiusKm;

	@Column(name = "money_rounding_unit", precision = 24, scale = 0)
	private BigDecimal moneyRoundingUnit;

	@Column(name = "holiday_surcharge_rate", precision = 18, scale = 8)
	private BigDecimal holidaySurchargeRate = new BigDecimal("0.10");

	@Column(name = "tet_surcharge_rate", precision = 18, scale = 8)
	private BigDecimal tetSurchargeRate = new BigDecimal("0.20");
}
