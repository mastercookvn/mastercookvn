package mastercookvn.mastercookvn.persistence;

public final class DomainTypes {
	private DomainTypes() {
	}


	public enum RoleCode {
		CUSTOMER, BRANCH_MANAGER, CONSULTANT, ACCOUNTANT, STOREKEEPER, HR_MANAGER
	}

	public enum OrderStatus {
		PENDING, ACCEPTED, REJECTED, EXPIRED, CANCELLED
	}

	public enum OrderChannel {
		ONLINE, ON_BEHALF
	}

	public enum ContractStatus {
		AWAITING_CONFIRMATION_AND_DEPOSIT, ACTIVE, EXPIRED, CANCELLED, COMPLETED
	}

	public enum MealStatus {
		PLANNED, CONFIRMED, PREPARING, SERVING, AWAITING_COUNT, AWAITING_SETTLEMENT, COMPLETED, CANCELLED
	}

	public enum AddendumStatus {
		PENDING, AWAITING_EXTRA_DEPOSIT, APPLIED, CANCELLED
	}

	public enum PaymentStatus {
		PENDING, SUCCEEDED, FAILED
	}

	public enum PaymentMethod {
		CASH, BANK_TRANSFER, ONLINE
	}

	public enum PaymentTransactionKind {
		PAYMENT, REFUND
	}

	public enum ConfirmationMethod {
		PAPER, ONLINE
	}

	public enum StaffPosition {
		SERVER, COOK, DRIVER, COUNTER
	}

	public enum StaffType {
		PERMANENT, TEMPORARY
	}

	public enum EquipmentBasis {
		PERSON, SETUP_TABLE, MEAL, MANUAL
	}

	public enum EquipmentIssueStatus {
		DRAFT, ISSUED, COUNTED, CANCELLED
	}

	public enum InventoryPeriodStatus {
		AWAITING_CLOSE, CLOSED
	}

	public enum EquipmentDamageAction {
		RESTORE, DISPOSE
	}

	public enum PriceDecision {
		ACCEPTED, ADJUSTED, SKIPPED
	}

	public enum EquipmentReservationStatus {
		TEMPORARY, CONFIRMED, RELEASED
	}

	public enum MealSettlementStatus {
		CLOSED
	}
}
