package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "meal_prices")
@Getter
@Setter
public class MealPrice extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id", unique = true)
	private Meal meal;

	@Column(precision = 24, scale = 0)
	private BigDecimal dishAmount;

	@Column(precision = 24, scale = 0)
	private BigDecimal serviceAmount;

	@Column(precision = 24, scale = 0)
	private BigDecimal deliveryFee;

	@Column(precision = 24, scale = 0)
	private BigDecimal surcharge;

	private String surchargeReason;

	@Column(precision = 24, scale = 0)
	private BigDecimal holidaySurcharge;

	@Column(precision = 18, scale = 8)
	private BigDecimal taxRate;

	@Column(precision = 24, scale = 0)
	private BigDecimal taxAmount;

	@Column(precision = 24, scale = 0)
	private BigDecimal roundingDifference;

	@Column(precision = 24, scale = 0)
	private BigDecimal total;
}
