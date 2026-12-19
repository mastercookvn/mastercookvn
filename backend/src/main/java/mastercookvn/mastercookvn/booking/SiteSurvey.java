package mastercookvn.mastercookvn.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "site_surveys")
@Getter
@Setter
public class SiteSurvey extends BaseEntity {
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id", unique = true)
	private Meal meal;

	@Column(precision = 24, scale = 6)
	private BigDecimal distanceKm;

	private String notes;

	@Column(precision = 24, scale = 0)
	private BigDecimal agreedSurcharge;

	private String surchargeReason;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recorded_by_id")
	private Account recordedBy;

	private OffsetDateTime recordedAt;
}
