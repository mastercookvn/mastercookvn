export const ORDER_STATUS = {
  Pending: "PENDING",
  Accepted: "ACCEPTED",
  Rejected: "REJECTED",
  Expired: "EXPIRED",
  Cancelled: "CANCELLED",
} as const;
export type OrderStatus = (typeof ORDER_STATUS)[keyof typeof ORDER_STATUS];

export const CONTRACT_STATUS = {
  AwaitingConfirmationAndDeposit: "AWAITING_CONFIRMATION_AND_DEPOSIT",
  Active: "ACTIVE",
  Expired: "EXPIRED",
  Cancelled: "CANCELLED",
  Completed: "COMPLETED",
} as const;
export type ContractStatus =
  (typeof CONTRACT_STATUS)[keyof typeof CONTRACT_STATUS];

export const MEAL_STATUS = {
  Planned: "PLANNED",
  Confirmed: "CONFIRMED",
  Preparing: "PREPARING",
  Serving: "SERVING",
  AwaitingCount: "AWAITING_COUNT",
  AwaitingSettlement: "AWAITING_SETTLEMENT",
  Completed: "COMPLETED",
  Cancelled: "CANCELLED",
} as const;
export type MealStatus = (typeof MEAL_STATUS)[keyof typeof MEAL_STATUS];

export const ADDENDUM_STATUS = {
  Pending: "PENDING",
  AwaitingExtraDeposit: "AWAITING_EXTRA_DEPOSIT",
  Applied: "APPLIED",
  Cancelled: "CANCELLED",
} as const;
export type AddendumStatus =
  (typeof ADDENDUM_STATUS)[keyof typeof ADDENDUM_STATUS];

export const PAYMENT_STATUS = {
  Pending: "PENDING",
  Succeeded: "SUCCEEDED",
  Failed: "FAILED",
} as const;
export type PaymentStatus =
  (typeof PAYMENT_STATUS)[keyof typeof PAYMENT_STATUS];

export const EQUIPMENT_ISSUE_STATUS = {
  Draft: "DRAFT",
  Issued: "ISSUED",
  Counted: "COUNTED",
  Cancelled: "CANCELLED",
} as const;
export type EquipmentIssueStatus =
  (typeof EQUIPMENT_ISSUE_STATUS)[keyof typeof EQUIPMENT_ISSUE_STATUS];

export const INVENTORY_PERIOD_STATUS = {
  AwaitingClose: "AWAITING_CLOSE",
  Closed: "CLOSED",
} as const;
export type InventoryPeriodStatus =
  (typeof INVENTORY_PERIOD_STATUS)[keyof typeof INVENTORY_PERIOD_STATUS];

/** Stages run in this order only. */
export const MEAL_PROGRESS: MealStatus[] = [
  MEAL_STATUS.Confirmed,
  MEAL_STATUS.Preparing,
  MEAL_STATUS.Serving,
  MEAL_STATUS.AwaitingCount,
  MEAL_STATUS.AwaitingSettlement,
  MEAL_STATUS.Completed,
];

export const MEAL_SETTLEMENT_STATUS = {
  Closed: "CLOSED",
} as const;
export type MealSettlementStatus =
  (typeof MEAL_SETTLEMENT_STATUS)[keyof typeof MEAL_SETTLEMENT_STATUS];

/** Shown for a meal settlement; only CLOSED is stored, the rest follows from its balance. */
export const SETTLEMENT_STAGE = {
  Due: "DUE",
  RefundDue: "REFUND_DUE",
  Balanced: "BALANCED",
  Closed: "CLOSED",
} as const;
export type SettlementStage =
  (typeof SETTLEMENT_STAGE)[keyof typeof SETTLEMENT_STAGE];

export const RESERVATION_STATUS = {
  Temporary: "TEMPORARY",
  Confirmed: "CONFIRMED",
  Released: "RELEASED",
} as const;
export type ReservationStatus =
  (typeof RESERVATION_STATUS)[keyof typeof RESERVATION_STATUS];

export const CANCELLATION_REASON = {
  Request: "REQUEST",
  NoShow: "NO_SHOW",
} as const;
export type CancellationReason =
  (typeof CANCELLATION_REASON)[keyof typeof CANCELLATION_REASON];

export const PAYMENT_KIND = {
  Payment: "PAYMENT",
  Refund: "REFUND",
} as const;
export type PaymentKind = (typeof PAYMENT_KIND)[keyof typeof PAYMENT_KIND];

export const CONFIRMATION_METHOD = {
  Online: "ONLINE",
  Paper: "PAPER",
} as const;
export type ConfirmationMethod =
  (typeof CONFIRMATION_METHOD)[keyof typeof CONFIRMATION_METHOD];

export const PAYMENT_PURPOSE = {
  Deposit: "DEPOSIT",
  ExtraDeposit: "EXTRA_DEPOSIT",
  Settlement: "SETTLEMENT",
  Refund: "REFUND",
} as const;
export type PaymentPurpose =
  (typeof PAYMENT_PURPOSE)[keyof typeof PAYMENT_PURPOSE];
