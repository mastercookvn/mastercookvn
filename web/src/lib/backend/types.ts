// Records of the domain model (docs/src/models/domain-model.md) as the demo store keeps them.
import type { BusinessSettings } from "@/constants/settings";
import type { OrderChannel } from "@/constants/orders";
import type { PaymentMethod } from "@/constants/payment";
import type { StaffPosition } from "@/constants/staffing";
import type {
  AddendumStatus,
  CancellationReason,
  ConfirmationMethod,
  ContractStatus,
  EquipmentIssueStatus,
  MealSettlementStatus,
  MealStatus,
  OrderStatus,
  PaymentKind,
  PaymentPurpose,
  PaymentStatus,
  ReservationStatus,
} from "@/constants/statuses";

/** ISO 8601 instant with offset, e.g. 2026-12-20T11:00:00+07:00. */
export type Instant = string;

export type MealDish = {
  dishId: string;
  name: string;
  /** Price per standard 10-person table, fixed when the contract is issued (BR04). */
  unitPrice: number;
};

export type MealService = {
  serviceId: string;
  name: string;
  unit: string;
  quantity: number;
  unitPrice: number;
};

export type MealPrice = {
  dishAmount: number;
  serviceAmount: number;
  deliveryFee: number;
  surcharge: number;
  taxRate: number;
  taxAmount: number;
  roundingDifference: number;
  total: number;
};

export type SurveyAnswer = { question: string; answer: string };

export type SiteSurvey = {
  distanceKm: number;
  answers: SurveyAnswer[];
  notes: string;
  recordedBy: string;
  recordedAt: Instant;
};

export type Meal = {
  id: string;
  orderId: string;
  name: string;
  eventType: string;
  address: string;
  startsAt: Instant;
  endsAt: Instant;
  equipmentStartsAt: Instant | null;
  equipmentEndsAt: Instant | null;
  originalServingTables: number;
  servingTables: number;
  setupTables: number;
  plannedStaffByPosition: Partial<Record<StaffPosition, number>>;
  menuSetName: string | null;
  dishes: MealDish[];
  services: MealService[];
  surcharge: number;
  surchargeReason: string;
  survey: SiteSurvey | null;
  /** Compensation prices of equipment, fixed in the contract (MealCompensationPrice). */
  compensationPrices: Record<string, number>;
  price: MealPrice;
  status: MealStatus;
  statusUpdatedBy: string | null;
  statusUpdatedAt: Instant | null;
};

export type Order = {
  id: string;
  code: string;
  customerName: string;
  customerPhone: string;
  channel: OrderChannel;
  status: OrderStatus;
  note: string;
  createdAt: Instant;
  createdBy: string;
  submissionKey: string | null;
  rejectionReason: string | null;
};

/** One meal as recorded at issuance; addenda and cancellations never change it. */
export type IssuedMeal = Pick<
  Meal,
  | "id"
  | "eventType"
  | "address"
  | "startsAt"
  | "endsAt"
  | "servingTables"
  | "setupTables"
  | "dishes"
  | "services"
  | "price"
> & {
  surchargeReason: string;
  compensations: { equipmentName: string; unitPrice: number }[];
};

export type Contract = {
  id: string;
  number: string;
  orderId: string;
  /** Content version the customer confirms against. */
  version: string;
  requiredDeposit?: number;
  termsText?: string;
  customerAddress?: string;
  issuedMeals?: IssuedMeal[];
  issuedAt: Instant;
  depositDeadline: Instant;
  issuedTotal: number;
  status: ContractStatus;
  /**
   * Business settings when the contract was issued: later changes do not alter
   * this commitment. Absent on contracts saved before snapshots existed.
   */
  terms?: BusinessSettings;
};

export type DocumentConfirmation = {
  id: string;
  contractId: string | null;
  addendumId: string | null;
  method: ConfirmationMethod;
  accountPhone: string | null;
  signerName: string;
  signedAt: Instant;
  recordedBy: string;
  /** Media keys or data URLs of the signed paper pages. */
  attachments: string[];
  version: string;
};

export type AddendumContent = {
  servingTables: number;
  dishes: MealDish[];
  total: number;
};

export type Addendum = {
  id: string;
  number: string;
  contractId: string;
  mealId: string;
  contentVersion?: string;
  before: AddendumContent;
  after: AddendumContent;
  difference: number;
  extraDeposit: number;
  status: AddendumStatus;
  createdBy: string;
  createdAt: Instant;
};

export type PaymentAllocation = { mealId: string; amount: number };

export type PaymentTransaction = {
  id: string;
  contractId: string;
  kind: PaymentKind;
  purpose: PaymentPurpose;
  method: PaymentMethod;
  amount: number;
  status: PaymentStatus;
  /** Transfer content the customer sends, or the voucher number of a manual record. */
  reference: string;
  /** Unique id from the payment service; a repeated notice with it is ignored (BR08). */
  providerTransactionId: string | null;
  addendumId: string | null;
  createdAt: Instant;
  occurredAt: Instant | null;
  /** End of the QR validity (TS07) for an online request. */
  expiresAt: Instant | null;
  recordedBy: string | null;
  evidence: string[];
  allocations: PaymentAllocation[];
};

export type MealCancellation = {
  id: string;
  mealId: string;
  reason: CancellationReason;
  note: string;
  requestedAt: Instant;
  recordedBy: string;
  paid: number;
  basis: number;
  prepaidExcess: number;
  rate: number;
  refund: number;
  retained: number;
};

export type MealSettlement = {
  mealId: string;
  status: MealSettlementStatus;
  closedAt: Instant;
  closedBy: string;
};

export type EquipmentReservation = {
  id: string;
  mealId: string;
  equipmentName: string;
  quantity: number;
  startsAt: Instant;
  endsAt: Instant;
  status: ReservationStatus;
  temporaryExpiresAt: Instant | null;
  issued: boolean;
};

export type EquipmentIssueLine = {
  id?: string;
  equipmentTypeId?: string;
  equipmentName: string;
  quantity: number;
  compensationUnitPriceSnapshot?: number;
};

export type EquipmentIssue = {
  id?: string;
  mealId: string;
  status: EquipmentIssueStatus;
  lines: EquipmentIssueLine[];
  issuedAt: Instant | null;
  issuedBy: string | null;
};

export type CountLine = {
  equipmentName: string;
  issued: number;
  good: number;
  damaged: number;
  lost: number;
  customerLiable: number;
  compensationPrice: number;
};

export type MealCountReport = {
  mealId: string;
  lines: CountLine[];
  counter: string;
  note: string;
  photos: string[];
  confirmedAt: Instant;
};

export type StaffAssignment = {
  id: string;
  mealId: string;
  /** Staff are keyed by their unique phone number (UC-NS-01). */
  staffPhone: string;
  position: StaffPosition;
  task: string;
  startsAt: Instant;
  endsAt: Instant;
};

export type SettlementAmounts = {
  payable: number;
  compensation: number;
  paid: number;
  refunded: number;
  balance: number;
};

export type Review = {
  mealId: string;
  rating: number;
  comment: string;
  enteredBy: string;
  enteredAt: Instant;
};

export type BackendState = {
  orders: Order[];
  meals: Meal[];
  contracts: Contract[];
  confirmations: DocumentConfirmation[];
  addenda: Addendum[];
  transactions: PaymentTransaction[];
  cancellations: MealCancellation[];
  settlements: MealSettlement[];
  reservations: EquipmentReservation[];
  issues: EquipmentIssue[];
  countReports: MealCountReport[];
  staffAssignments: StaffAssignment[];
  reviews: Review[];
};

export type ActionResult = { ok: true } | { ok: false; errors: string[] };
