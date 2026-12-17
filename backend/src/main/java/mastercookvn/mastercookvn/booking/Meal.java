package mastercookvn.mastercookvn.booking;

import java.time.OffsetDateTime;
import java.util.Map;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.accounts.Account;
import mastercookvn.mastercookvn.persistence.BaseEntity;
import mastercookvn.mastercookvn.persistence.DomainTypes.MealStatus;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;

@Entity
@Table(name = "meals")
@Getter
@Setter
public class Meal extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id")
	private Order order;

	private String eventType;

	private String address;

	private OffsetDateTime startsAt;

	private OffsetDateTime endsAt;

	@Embedded
	private MealResourcePlan resourcePlan = new MealResourcePlan();

	private String contactName;

	private String contactPhone;

	@Enumerated(EnumType.STRING)
	private MealStatus status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "status_updated_by_id")
	private Account statusUpdatedBy;

	private OffsetDateTime statusUpdatedAt;

	private String notes;

	public OffsetDateTime getEquipmentStartsAt() {
		return resourcePlan.getEquipmentStartsAt();
	}


	public void setEquipmentStartsAt(OffsetDateTime value) {
		resourcePlan.setEquipmentStartsAt(value);
	}


	public OffsetDateTime getEquipmentEndsAt() {
		return resourcePlan.getEquipmentEndsAt();
	}


	public void setEquipmentEndsAt(OffsetDateTime value) {
		resourcePlan.setEquipmentEndsAt(value);
	}


	public int getOriginalServingTables() {
		return resourcePlan.getOriginalServingTables();
	}


	public void setOriginalServingTables(int value) {
		resourcePlan.setOriginalServingTables(value);
	}


	public int getServingTables() {
		return resourcePlan.getServingTables();
	}


	public void setServingTables(int value) {
		resourcePlan.setServingTables(value);
	}


	public int getSetupTables() {
		return resourcePlan.getSetupTables();
	}


	public void setSetupTables(int value) {
		resourcePlan.setSetupTables(value);
	}


	public int getSetupChairs() {
		return resourcePlan.getSetupChairs();
	}


	public void setSetupChairs(int value) {
		resourcePlan.setSetupChairs(value);
	}


	public Map<StaffPosition, Integer> getPlannedStaffByPosition() {
		return resourcePlan.getPlannedStaffByPosition();
	}


	public void setPlannedStaffByPosition(Map<StaffPosition, Integer> value) {
		resourcePlan.setPlannedStaffByPosition(value);
	}
}
