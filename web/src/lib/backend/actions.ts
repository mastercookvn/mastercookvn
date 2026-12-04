// State transitions from docs/src/business/order-contract-meal-states.md, equipment-states.md
// and the sequence diagrams. Each action is pure: it takes the state and returns a patch.
import { MENU_MODE } from "@/constants/booking";
import { PAYMENT_METHOD, type PaymentMethod } from "@/constants/payment";
import { BUSINESS_RULES, type BusinessSettings } from "@/constants/settings";
import type { StaffPosition } from "@/constants/staffing";
import {
  ADDENDUM_STATUS,
  CANCELLATION_REASON,
  CONFIRMATION_METHOD,
  CONTRACT_STATUS,
  EQUIPMENT_ISSUE_STATUS,
  MEAL_SETTLEMENT_STATUS,
  MEAL_STATUS,
  ORDER_STATUS,
  PAYMENT_KIND,
  PAYMENT_PURPOSE,
  PAYMENT_STATUS,
  RESERVATION_STATUS,
  type CancellationReason,
  type ConfirmationMethod,
  type PaymentPurpose,
} from "@/constants/statuses";
import type { OrderChannel } from "@/constants/orders";
import type { BookingContact, BookingMeal, DemoState } from "@/lib/demoStore";

import { checkCapacity, isLiveReservation, staffWindow } from "./capacity";
import {
  addHours,
  calculateCancellation,
  calculateMealPrice,
  countLineProblem,
  daysBetween,
  equipmentDemand,
  holidaySurchargeFor,
  hoursBetween,
  overlaps,
  splitByWeight,
  toInstant,
} from "./rules";
import {
  awaitsCount,
  contractConfirmation,
  contractOfMeal,
  issueOf,
  mealPaid,
  mealRefunded,
  mealsOfContract,
  mealsOfOrder,
  pendingAddendumOf,
  requiredDeposit,
  settlementOf,
  termsOf,
} from "./selectors";
import type {
  Addendum,
  Contract,
  CountLine,
  EquipmentIssueLine,
  Instant,
  Meal,
  MealDish,
  PaymentAllocation,
  PaymentTransaction,
  SurveyAnswer,
} from "./types";

export type Context = { now: Instant; actor: string };

export type ActionOutcome<T = undefined> =
  | { ok: true; patch: Partial<DemoState>; value: T }
  | { ok: false; errors: string[] };

const fail = (...errors: string[]) => ({ ok: false as const, errors });

const done = <T>(patch: Partial<DemoState>, value: T) => ({
  ok: true as const,
  patch,
  value,
});

const nextCode = (prefix: string, count: number) =>
  `${prefix}-${String(count + 1).padStart(4, "0")}`;

const newId = () => crypto.randomUUID();

const replace = <T extends { id: string }>(items: T[], next: T) =>
  items.map((item) => (item.id === next.id ? next : item));

const isBefore = (a: Instant, b: Instant) => Date.parse(a) < Date.parse(b);

/* ------------------------------------------------------------------------ */
/* Automatic consequences, run after every write and on the expiry sweep.    */
/* ------------------------------------------------------------------------ */

function applyAddendumToMeal(
  state: DemoState,
  addendum: Addendum
): DemoState | null {
  const meal = state.meals.find((item) => item.id === addendum.mealId);
  if (!meal) return null;
  const terms = termsOf(state, contractOfMeal(state, meal));
  const resized = {
    ...meal,
    servingTables: addendum.after.servingTables,
    dishes: addendum.after.dishes,
  };
  const reservations = state.reservations.map((reservation) => {
    if (
      reservation.mealId !== meal.id ||
      reservation.status === RESERVATION_STATUS.Released ||
      reservation.issued
    ) {
      return reservation;
    }
    const item = state.equipment.find(
      (type) => type.name === reservation.equipmentName
    );
    return item
      ? {
          ...reservation,
          quantity: equipmentDemand(item, resized, terms, reservation.quantity),
        }
      : reservation;
  });
  if (addendum.after.servingTables > addendum.before.servingTables) {
    const { shortages } = checkCapacity(state, [resized], addendum.createdAt);
    if (shortages.length) return null;
  }
  return {
    ...state,
    meals: replace(state.meals, {
      ...resized,
      price: priceFor(terms, resized, meal),
    }),
    reservations,
    addenda: replace(state.addenda, {
      ...addendum,
      status: ADDENDUM_STATUS.Applied,
    }),
  };
}

const priceFor = (
  settings: BusinessSettings,
  meal: Meal,
  previous: Meal = meal
) =>
  calculateMealPrice({
    dishes: meal.dishes,
    servingTables: meal.servingTables,
    services: meal.services,
    distanceKm: previous.survey?.distanceKm ?? null,
    surcharge: meal.surcharge,
    settings,
  });

/** Runs the transitions the state diagrams make on their own. */
export function reconcile(input: DemoState, now: Instant): DemoState {
  let state = input;

  // Contract AWAITING → EXPIRED: requirements unmet at the deadline (BR07).
  for (const contract of state.contracts) {
    if (
      contract.status !== CONTRACT_STATUS.AwaitingConfirmationAndDeposit ||
      isBefore(now, contract.depositDeadline)
    ) {
      continue;
    }
    const mealIds = new Set(
      mealsOfContract(state, contract).map((meal) => meal.id)
    );
    state = {
      ...state,
      contracts: replace(state.contracts, {
        ...contract,
        status: CONTRACT_STATUS.Expired,
      }),
      orders: state.orders.map((order) =>
        order.id === contract.orderId
          ? { ...order, status: ORDER_STATUS.Expired }
          : order
      ),
      meals: state.meals.map((meal) =>
        mealIds.has(meal.id)
          ? {
              ...meal,
              status: MEAL_STATUS.Cancelled,
              statusUpdatedAt: now,
              statusUpdatedBy: null,
            }
          : meal
      ),
      reservations: state.reservations.map((reservation) =>
        mealIds.has(reservation.mealId)
          ? { ...reservation, status: RESERVATION_STATUS.Released }
          : reservation
      ),
    };
  }

  // Contract AWAITING → ACTIVE: confirmed and the required deposit received (BR08).
  for (const contract of state.contracts) {
    if (contract.status !== CONTRACT_STATUS.AwaitingConfirmationAndDeposit) {
      continue;
    }
    const meals = mealsOfContract(state, contract);
    const paid = meals.reduce((sum, meal) => sum + mealPaid(state, meal.id), 0);
    if (
      !contractConfirmation(state, contract) ||
      paid < requiredDeposit(state, contract) ||
      meals.every((meal) => meal.status === MEAL_STATUS.Cancelled)
    ) {
      continue;
    }
    const mealIds = new Set(meals.map((meal) => meal.id));
    state = {
      ...state,
      contracts: replace(state.contracts, {
        ...contract,
        status: CONTRACT_STATUS.Active,
      }),
      meals: state.meals.map((meal) =>
        mealIds.has(meal.id) && meal.status === MEAL_STATUS.Planned
          ? {
              ...meal,
              status: MEAL_STATUS.Confirmed,
              statusUpdatedAt: now,
              statusUpdatedBy: null,
            }
          : meal
      ),
      reservations: state.reservations.map((reservation) =>
        mealIds.has(reservation.mealId) &&
        reservation.status === RESERVATION_STATUS.Temporary
          ? {
              ...reservation,
              status: RESERVATION_STATUS.Confirmed,
              temporaryExpiresAt: null,
            }
          : reservation
      ),
    };
  }

  // Addendum AWAITING_EXTRA_DEPOSIT → APPLIED once the extra deposit is paid (BR09).
  for (const addendum of state.addenda) {
    if (addendum.status !== ADDENDUM_STATUS.AwaitingExtraDeposit) continue;
    const paid = state.transactions
      .filter(
        (transaction) =>
          transaction.addendumId === addendum.id &&
          transaction.status === PAYMENT_STATUS.Succeeded
      )
      .reduce((sum, transaction) => sum + transaction.amount, 0);
    if (paid < addendum.extraDeposit) continue;
    state = applyAddendumToMeal(state, addendum) ?? state;
  }

  // Reservations: temporary ones lapse; counted ones end with their cleaning window (TS19).
  state = {
    ...state,
    reservations: state.reservations.map((reservation) => {
      if (reservation.status === RESERVATION_STATUS.Released)
        return reservation;
      const lapsed =
        reservation.status === RESERVATION_STATUS.Temporary &&
        !isLiveReservation(reservation, now);
      const finished =
        reservation.issued &&
        !awaitsCount(state, reservation.mealId) &&
        !isBefore(now, reservation.endsAt);
      return lapsed || finished
        ? { ...reservation, status: RESERVATION_STATUS.Released }
        : reservation;
    }),
  };

  // Money that lands after a settlement closed reopens it, and its contract leaves COMPLETED.
  const reopened = new Set(
    state.settlements
      .filter((settlement) => {
        const meal = state.meals.find((item) => item.id === settlement.mealId);
        return meal !== undefined && settlementOf(state, meal).balance !== 0;
      })
      .map((settlement) => settlement.mealId)
  );
  if (reopened.size) {
    const orderIds = new Set(
      state.meals
        .filter((meal) => reopened.has(meal.id))
        .map((meal) => meal.orderId)
    );
    state = {
      ...state,
      settlements: state.settlements.filter(
        (settlement) => !reopened.has(settlement.mealId)
      ),
      contracts: state.contracts.map((contract) => {
        if (
          contract.status !== CONTRACT_STATUS.Completed ||
          !orderIds.has(contract.orderId)
        ) {
          return contract;
        }
        const order = state.orders.find((item) => item.id === contract.orderId);
        const allCancelled = mealsOfContract(state, contract).every(
          (meal) => meal.status === MEAL_STATUS.Cancelled
        );
        return {
          ...contract,
          status:
            order?.status === ORDER_STATUS.Expired
              ? CONTRACT_STATUS.Expired
              : allCancelled
                ? CONTRACT_STATUS.Cancelled
                : CONTRACT_STATUS.Active,
        };
      }),
    };
  }

  // Cancelled meal settlement closes on its own at a zero balance (chosen over UC-HD-08 manual close).
  for (const meal of state.meals) {
    if (
      meal.status !== MEAL_STATUS.Cancelled ||
      awaitsCount(state, meal.id) ||
      state.settlements.some((settlement) => settlement.mealId === meal.id)
    ) {
      continue;
    }
    if (settlementOf(state, meal).balance !== 0) continue;
    state = {
      ...state,
      settlements: [
        ...state.settlements,
        {
          mealId: meal.id,
          status: MEAL_SETTLEMENT_STATUS.Closed,
          closedAt: now,
          closedBy: "system",
        },
      ],
    };
  }

  // Contract → COMPLETED when every meal is processed and settled (UC-HD-08 step 5).
  for (const contract of state.contracts) {
    if (
      contract.status === CONTRACT_STATUS.Completed ||
      contract.status === CONTRACT_STATUS.AwaitingConfirmationAndDeposit
    ) {
      continue;
    }
    const meals = mealsOfContract(state, contract);
    const settled = meals.every(
      (meal) =>
        (meal.status === MEAL_STATUS.Completed ||
          meal.status === MEAL_STATUS.Cancelled) &&
        state.settlements.some((settlement) => settlement.mealId === meal.id)
    );
    if (!settled) continue;
    state = {
      ...state,
      contracts: replace(state.contracts, {
        ...contract,
        status: CONTRACT_STATUS.Completed,
      }),
    };
  }

  return state;
}

const commit = <T>(
  before: DemoState,
  after: DemoState,
  now: Instant,
  value: T
): ActionOutcome<T> => {
  const settled = reconcile(after, now);
  const patch: Partial<DemoState> = {};
  for (const key of Object.keys(settled) as (keyof DemoState)[]) {
    if (settled[key] !== before[key]) {
      Object.assign(patch, { [key]: settled[key] });
    }
  }
  return done(patch, value);
};

/* ------------------------------------------------------------------------ */
/* Orders: UC-DT-02, UC-DT-03, UC-DT-05 and the booking sequence.            */
/* ------------------------------------------------------------------------ */

export type SubmitOrderInput = {
  contact: BookingContact;
  meals: BookingMeal[];
  channel: OrderChannel;
  submissionKey: string | null;
};

function mealFromBooking(
  state: DemoState,
  booking: BookingMeal,
  orderId: string
): Meal | null {
  const startsAt = toInstant(booking.date, booking.startTime);
  const endsAt = toInstant(booking.date, booking.endTime);
  if (!startsAt || !endsAt || !isBefore(startsAt, endsAt)) return null;
  const set = state.menuSets.find((item) => item.id === booking.setId);
  const dishIds =
    booking.mode === MENU_MODE.Set ? (set?.dishIds ?? []) : booking.dishIds;
  const dishes: MealDish[] = dishIds.flatMap((id) => {
    const dish = state.dishes.find((item) => item.id === id);
    return dish ? [{ dishId: id, name: dish.name, unitPrice: dish.price }] : [];
  });
  const services = booking.services.flatMap((line) => {
    const service = state.services.find((item) => item.id === line.serviceId);
    return service
      ? [
          {
            serviceId: service.id,
            name: service.name,
            unit: service.unit,
            quantity: line.quantity,
            unitPrice: service.price,
          },
        ]
      : [];
  });
  const dishAmount =
    dishes.reduce((sum, dish) => sum + dish.unitPrice, 0) *
    booking.servingTables;
  const surcharge = holidaySurchargeFor(booking.date, dishAmount);
  const meal: Meal = {
    id: newId(),
    orderId,
    name: booking.name.trim(),
    eventType: booking.eventType.trim(),
    address: booking.address.trim(),
    startsAt,
    endsAt,
    equipmentStartsAt: null,
    equipmentEndsAt: null,
    originalServingTables: booking.servingTables,
    servingTables: booking.servingTables,
    setupTables: booking.setupTables,
    plannedStaffByPosition: {},
    menuSetName: booking.mode === MENU_MODE.Set ? (set?.name ?? null) : null,
    dishes,
    services,
    surcharge,
    surchargeReason: surcharge ? "Phụ thu ngày lễ" : "",
    survey: null,
    compensationPrices: {},
    price: calculateMealPrice({
      dishes,
      servingTables: booking.servingTables,
      services,
      distanceKm: null,
      surcharge,
      settings: state.businessSettings.values,
    }),
    status: MEAL_STATUS.Planned,
    statusUpdatedBy: null,
    statusUpdatedAt: null,
  };
  return meal;
}

/** UC-DT-02: an idempotent order submission; a resent key returns the first order. */
export function submitOrder(
  state: DemoState,
  input: SubmitOrderInput,
  ctx: Context
): ActionOutcome<{ code: string }> {
  const existing = input.submissionKey
    ? state.orders.find((order) => order.submissionKey === input.submissionKey)
    : undefined;
  if (existing) return done({}, { code: existing.code });
  if (input.meals.length === 0) return fail("Đơn cần ít nhất một bữa.");

  const orderId = newId();
  const meals = input.meals.map((booking) =>
    mealFromBooking(state, booking, orderId)
  );
  if (meals.some((meal) => meal === null)) {
    return fail("Giờ bắt đầu và kết thúc của một bữa không hợp lệ.");
  }
  const code = nextCode("DH", state.orders.length);
  const after: DemoState = {
    ...state,
    orders: [
      ...state.orders,
      {
        id: orderId,
        code,
        customerName: input.contact.name.trim(),
        customerPhone: input.contact.phone.trim(),
        channel: input.channel,
        status: ORDER_STATUS.Pending,
        note: input.contact.note.trim(),
        createdAt: ctx.now,
        createdBy: ctx.actor,
        submissionKey: input.submissionKey,
        rejectionReason: null,
      },
    ],
    meals: [...state.meals, ...(meals as Meal[])],
  };
  return commit(state, after, ctx.now, { code });
}

export type SurveyInput = {
  mealId: string;
  distanceKm: number;
  answers: SurveyAnswer[];
  notes: string;
  equipmentStartsAt: Instant;
  equipmentEndsAt: Instant;
  plannedStaffByPosition: Partial<Record<StaffPosition, number>>;
  surcharge: number;
  surchargeReason: string;
};

/** UC-DT-03: one survey per meal; the delivery fee and surcharge update the meal price. */
export function saveSurvey(
  state: DemoState,
  input: SurveyInput,
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === input.mealId);
  const order = meal && state.orders.find((item) => item.id === meal.orderId);
  if (!meal || !order) return fail("Không tìm thấy bữa.");
  if (order.status !== ORDER_STATUS.Pending) {
    return fail("Chỉ sửa khảo sát khi đơn còn chờ xác nhận.");
  }
  if (!(input.distanceKm >= 0)) return fail("Khoảng cách không hợp lệ.");
  if (input.surcharge < 0) return fail("Phụ thu không được âm.");
  if (
    isBefore(meal.startsAt, input.equipmentStartsAt) ||
    isBefore(input.equipmentEndsAt, meal.endsAt)
  ) {
    return fail("Khung dụng cụ phải bao trọn giờ phục vụ của bữa.");
  }
  const surveyed: Meal = {
    ...meal,
    equipmentStartsAt: input.equipmentStartsAt,
    equipmentEndsAt: input.equipmentEndsAt,
    plannedStaffByPosition: input.plannedStaffByPosition,
    surcharge: input.surcharge,
    surchargeReason: input.surchargeReason.trim(),
    survey: {
      distanceKm: input.distanceKm,
      answers: input.answers,
      notes: input.notes.trim(),
      recordedBy: ctx.actor,
      recordedAt: ctx.now,
    },
  };
  const priced = {
    ...surveyed,
    price: priceFor(state.businessSettings.values, surveyed),
  };
  return commit(
    state,
    { ...state, meals: replace(state.meals, priced) },
    ctx.now,
    undefined
  );
}

/** UC-DT-05 with the booking sequence: accept, reserve every meal for TS06, issue the contract. */
export function acceptOrder(
  state: DemoState,
  orderId: string,
  ctx: Context
): ActionOutcome<{ contractNumber: string }> {
  const order = state.orders.find((item) => item.id === orderId);
  if (!order || order.status !== ORDER_STATUS.Pending) {
    return fail("Đơn không còn chờ xác nhận.");
  }
  const meals = mealsOfOrder(state, orderId);
  const unsurveyed = meals.filter(
    (meal) => !meal.survey || !meal.equipmentStartsAt
  );
  if (unsurveyed.length) {
    return fail(
      `Còn ${unsurveyed.length} bữa chưa khảo sát hoặc chưa có khung dụng cụ.`
    );
  }
  const { equipment, shortages } = checkCapacity(state, meals, ctx.now);
  if (shortages.length) return fail(...shortages);

  const expiresAt = addHours(
    ctx.now,
    state.businessSettings.values.temporaryHoldHours
  );
  const reservations = equipment.map((row) => {
    const meal = meals.find((item) => item.id === row.mealId) as Meal;
    return {
      id: newId(),
      mealId: row.mealId,
      equipmentName: row.name,
      quantity: row.needed,
      startsAt: meal.equipmentStartsAt as Instant,
      endsAt: meal.equipmentEndsAt as Instant,
      status: RESERVATION_STATUS.Temporary,
      temporaryExpiresAt: expiresAt,
      issued: false,
    };
  });
  const compensationPrices = Object.fromEntries(
    state.equipment.map((item) => [item.name, item.compensation])
  );
  const mealIds = new Set(meals.map((meal) => meal.id));
  const contractNumber = nextCode("HD", state.contracts.length);
  const contract: Contract = {
    id: newId(),
    number: contractNumber,
    orderId,
    version: 1,
    issuedAt: ctx.now,
    depositDeadline: expiresAt,
    issuedTotal: meals.reduce((sum, meal) => sum + meal.price.total, 0),
    status: CONTRACT_STATUS.AwaitingConfirmationAndDeposit,
    terms: state.businessSettings.values,
  };
  const after: DemoState = {
    ...state,
    orders: replace(state.orders, { ...order, status: ORDER_STATUS.Accepted }),
    meals: state.meals.map((meal) =>
      mealIds.has(meal.id) ? { ...meal, compensationPrices } : meal
    ),
    reservations: [...state.reservations, ...reservations],
    contracts: [...state.contracts, contract],
  };
  return commit(state, after, ctx.now, { contractNumber });
}

/** UC-DT-05 3b: rejection keeps the reason and cancels the meals. */
export function rejectOrder(
  state: DemoState,
  input: { orderId: string; reason: string },
  ctx: Context
): ActionOutcome {
  const order = state.orders.find((item) => item.id === input.orderId);
  if (!order || order.status !== ORDER_STATUS.Pending) {
    return fail("Đơn không còn chờ xác nhận.");
  }
  if (!input.reason.trim()) return fail("Nhập lý do từ chối.");
  return commit(
    state,
    {
      ...state,
      orders: replace(state.orders, {
        ...order,
        status: ORDER_STATUS.Rejected,
        rejectionReason: input.reason.trim(),
      }),
      meals: state.meals.map((meal) =>
        meal.orderId === order.id
          ? {
              ...meal,
              status: MEAL_STATUS.Cancelled,
              statusUpdatedAt: ctx.now,
              statusUpdatedBy: ctx.actor,
            }
          : meal
      ),
    },
    ctx.now,
    undefined
  );
}

/** Order PENDING → CANCELLED: the customer withdraws before it is accepted. */
export function withdrawOrder(
  state: DemoState,
  orderId: string,
  ctx: Context
): ActionOutcome {
  const order = state.orders.find((item) => item.id === orderId);
  if (!order || order.status !== ORDER_STATUS.Pending) {
    return fail("Chỉ rút được đơn còn chờ xác nhận.");
  }
  return commit(
    state,
    {
      ...state,
      orders: replace(state.orders, {
        ...order,
        status: ORDER_STATUS.Cancelled,
      }),
      meals: state.meals.map((meal) =>
        meal.orderId === order.id
          ? {
              ...meal,
              status: MEAL_STATUS.Cancelled,
              statusUpdatedAt: ctx.now,
              statusUpdatedBy: ctx.actor,
            }
          : meal
      ),
    },
    ctx.now,
    undefined
  );
}

/* ------------------------------------------------------------------------ */
/* Contracts and payments: UC-HD-02 to UC-HD-04, UC-HD-07, UC-HD-08.         */
/* ------------------------------------------------------------------------ */

export type ConfirmationInput = {
  method: ConfirmationMethod;
  signerName: string;
  accountPhone: string | null;
  attachments: string[];
};

/** UC-HD-02: online by the customer's account, or a paper signature with its scan. */
export function confirmContract(
  state: DemoState,
  input: ConfirmationInput & { contractId: string },
  ctx: Context
): ActionOutcome {
  const contract = state.contracts.find((item) => item.id === input.contractId);
  if (
    !contract ||
    contract.status !== CONTRACT_STATUS.AwaitingConfirmationAndDeposit ||
    !isBefore(ctx.now, contract.depositDeadline)
  ) {
    return fail("Hợp đồng không còn chờ xác nhận.");
  }
  if (contractConfirmation(state, contract))
    return fail("Hợp đồng đã được xác nhận.");
  if (input.method === CONFIRMATION_METHOD.Paper && !input.attachments.length) {
    return fail("Ký giấy cần ảnh bản đã ký.");
  }
  return commit(
    state,
    {
      ...state,
      confirmations: [
        ...state.confirmations,
        {
          id: newId(),
          contractId: contract.id,
          addendumId: null,
          method: input.method,
          accountPhone: input.accountPhone,
          signerName: input.signerName.trim(),
          signedAt: ctx.now,
          recordedBy: ctx.actor,
          attachments: input.attachments,
          version: contract.version,
        },
      ],
    },
    ctx.now,
    undefined
  );
}

/** How a new payment of a purpose spreads over meals. */
export function proposeAllocation(
  state: DemoState,
  contract: Contract,
  purpose: PaymentPurpose,
  amount: number,
  mealId: string | null
): PaymentAllocation[] {
  if (mealId) return [{ mealId, amount }];
  const meals = mealsOfContract(state, contract).filter(
    (meal) => meal.status !== MEAL_STATUS.Cancelled
  );
  if (purpose === PAYMENT_PURPOSE.Settlement) {
    return splitByWeight(
      amount,
      meals.map((meal) => ({
        mealId: meal.id,
        weight: Math.max(settlementOf(state, meal).balance, 0),
      }))
    );
  }
  return splitByWeight(
    amount,
    meals.map((meal) => ({ mealId: meal.id, weight: meal.price.total }))
  );
}

const referenceFor = (contract: Contract) =>
  `MC${contract.number.replace(/\D/g, "")}${Math.random()
    .toString(36)
    .slice(2, 8)
    .toUpperCase()}`;

/** UC-HD-03 steps 1–3: a pending online payment with its transfer content and TS07 expiry. */
export function requestOnlinePayment(
  state: DemoState,
  input: {
    contractId: string;
    purpose: PaymentPurpose;
    amount: number;
    mealId: string | null;
    addendumId: string | null;
  },
  ctx: Context
): ActionOutcome<{ transactionId: string }> {
  const contract = state.contracts.find((item) => item.id === input.contractId);
  if (!contract) return fail("Không tìm thấy hợp đồng.");
  if (
    contract.status === CONTRACT_STATUS.Expired ||
    contract.status === CONTRACT_STATUS.Cancelled ||
    contract.status === CONTRACT_STATUS.Completed
  ) {
    return fail("Hợp đồng không còn nhận thanh toán.");
  }
  if (!Number.isInteger(input.amount) || input.amount <= 0) {
    return fail("Số tiền không hợp lệ.");
  }
  const transaction: PaymentTransaction = {
    id: newId(),
    contractId: contract.id,
    kind: PAYMENT_KIND.Payment,
    purpose: input.purpose,
    method: PAYMENT_METHOD.Online,
    amount: input.amount,
    status: PAYMENT_STATUS.Pending,
    reference: referenceFor(contract),
    providerTransactionId: null,
    addendumId: input.addendumId,
    createdAt: ctx.now,
    occurredAt: null,
    expiresAt: addHours(
      ctx.now,
      state.businessSettings.values.qrValidityMinutes / 60
    ),
    recordedBy: null,
    evidence: [],
    allocations: proposeAllocation(
      state,
      contract,
      input.purpose,
      input.amount,
      input.mealId
    ),
  };
  return commit(
    state,
    { ...state, transactions: [...state.transactions, transaction] },
    ctx.now,
    { transactionId: transaction.id }
  );
}

/**
 * UC-HD-03 steps 5–7: a notice from the payment service. A repeated provider id is ignored;
 * money that arrives after the QR expired is still recorded, since it was really received.
 */
export function receivePaymentNotice(
  state: DemoState,
  input: {
    reference: string;
    providerTransactionId: string;
    amount: number;
    succeeded: boolean;
  },
  ctx: Context
): ActionOutcome {
  if (
    state.transactions.some(
      (transaction) =>
        transaction.providerTransactionId === input.providerTransactionId
    )
  ) {
    return done({}, undefined);
  }
  const pending = state.transactions.find(
    (transaction) =>
      transaction.reference === input.reference &&
      transaction.status === PAYMENT_STATUS.Pending
  );
  if (!pending) return fail("Không khớp yêu cầu thanh toán nào.");
  const contract = state.contracts.find(
    (item) => item.id === pending.contractId
  );
  if (!contract) return fail("Không tìm thấy hợp đồng.");
  const allocations =
    input.amount === pending.amount
      ? pending.allocations
      : proposeAllocation(
          state,
          contract,
          pending.purpose,
          input.amount,
          pending.allocations.length === 1
            ? pending.allocations[0].mealId
            : null
        );
  return commit(
    state,
    {
      ...state,
      transactions: replace(state.transactions, {
        ...pending,
        amount: input.succeeded ? input.amount : pending.amount,
        status: input.succeeded
          ? PAYMENT_STATUS.Succeeded
          : PAYMENT_STATUS.Failed,
        providerTransactionId: input.providerTransactionId,
        occurredAt: ctx.now,
        allocations: input.succeeded ? allocations : pending.allocations,
      }),
    },
    ctx.now,
    undefined
  );
}

const checkAllocations = (amount: number, allocations: PaymentAllocation[]) =>
  allocations.reduce((sum, allocation) => sum + allocation.amount, 0) ===
    amount && allocations.every((allocation) => allocation.amount >= 0);

/** UC-HD-04: cash or a transfer outside the QR flow, with its voucher and meal allocation. */
export function recordManualPayment(
  state: DemoState,
  input: {
    contractId: string;
    purpose: PaymentPurpose;
    method: PaymentMethod;
    amount: number;
    occurredAt: Instant;
    voucher: string;
    evidence: string[];
    allocations: PaymentAllocation[];
    addendumId: string | null;
  },
  ctx: Context
): ActionOutcome {
  const contract = state.contracts.find((item) => item.id === input.contractId);
  if (!contract) return fail("Không tìm thấy hợp đồng.");
  if (!Number.isInteger(input.amount) || input.amount <= 0) {
    return fail("Số tiền phải là số dương.");
  }
  const voucher = input.voucher.trim().toUpperCase();
  if (!voucher) return fail("Nhập mã chứng từ.");
  if (
    state.transactions.some((transaction) => transaction.reference === voucher)
  ) {
    return fail("Mã chứng từ đã được ghi.");
  }
  if (!checkAllocations(input.amount, input.allocations)) {
    return fail("Tổng phân bổ phải bằng số tiền.");
  }
  return commit(
    state,
    {
      ...state,
      transactions: [
        ...state.transactions,
        {
          id: newId(),
          contractId: contract.id,
          kind: PAYMENT_KIND.Payment,
          purpose: input.purpose,
          method: input.method,
          amount: input.amount,
          status: PAYMENT_STATUS.Succeeded,
          reference: voucher,
          providerTransactionId: null,
          addendumId: input.addendumId,
          createdAt: ctx.now,
          occurredAt: input.occurredAt,
          expiresAt: null,
          recordedBy: ctx.actor,
          evidence: input.evidence,
          allocations: input.allocations.filter(
            (allocation) => allocation.amount > 0
          ),
        },
      ],
    },
    ctx.now,
    undefined
  );
}

/** UC-HD-07: a refund is a new transaction with evidence, never an edit of the payment. */
export function recordRefund(
  state: DemoState,
  input: {
    contractId: string;
    method: PaymentMethod;
    occurredAt: Instant;
    evidence: string[];
    allocations: PaymentAllocation[];
  },
  ctx: Context
): ActionOutcome {
  const contract = state.contracts.find((item) => item.id === input.contractId);
  if (!contract) return fail("Không tìm thấy hợp đồng.");
  if (!input.evidence.length) return fail("Cần ảnh biên nhận hoàn tiền.");
  const allocations = input.allocations.filter(
    (allocation) => allocation.amount > 0
  );
  if (!allocations.length) return fail("Nhập số tiền hoàn.");
  for (const allocation of allocations) {
    const meal = state.meals.find((item) => item.id === allocation.mealId);
    const due = meal ? -settlementOf(state, meal).balance : 0;
    if (allocation.amount > due) {
      return fail(`Số hoàn của ${meal?.name ?? "bữa"} vượt số còn phải hoàn.`);
    }
  }
  const amount = allocations.reduce((sum, item) => sum + item.amount, 0);
  return commit(
    state,
    {
      ...state,
      transactions: [
        ...state.transactions,
        {
          id: newId(),
          contractId: contract.id,
          kind: PAYMENT_KIND.Refund,
          purpose: PAYMENT_PURPOSE.Refund,
          method: input.method,
          amount,
          status: PAYMENT_STATUS.Succeeded,
          reference: `HT-${state.transactions.length + 1}`,
          providerTransactionId: null,
          addendumId: null,
          createdAt: ctx.now,
          occurredAt: input.occurredAt,
          expiresAt: null,
          recordedBy: ctx.actor,
          evidence: input.evidence,
          allocations,
        },
      ],
    },
    ctx.now,
    undefined
  );
}

/** UC-HD-08: a served meal closes at a zero balance and becomes COMPLETED. */
export function closeSettlement(
  state: DemoState,
  mealId: string,
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === mealId);
  if (!meal || meal.status !== MEAL_STATUS.AwaitingSettlement) {
    return fail("Bữa chưa ở bước chờ quyết toán.");
  }
  if (settlementOf(state, meal).balance !== 0) {
    return fail("Số dư phải bằng 0 trước khi đóng.");
  }
  return commit(
    state,
    {
      ...state,
      meals: replace(state.meals, {
        ...meal,
        status: MEAL_STATUS.Completed,
        statusUpdatedAt: ctx.now,
        statusUpdatedBy: ctx.actor,
      }),
      settlements: [
        ...state.settlements,
        {
          mealId,
          status: MEAL_SETTLEMENT_STATUS.Closed,
          closedAt: ctx.now,
          closedBy: ctx.actor,
        },
      ],
    },
    ctx.now,
    undefined
  );
}

/* ------------------------------------------------------------------------ */
/* Cancellation: UC-HD-06 and the cancellation sequence.                    */
/* ------------------------------------------------------------------------ */

const CANCELLABLE: readonly string[] = [
  MEAL_STATUS.Planned,
  MEAL_STATUS.Confirmed,
  MEAL_STATUS.Preparing,
];

/** Refund preview of one meal for a request at `requestedAt`. */
export function previewCancellation(
  state: DemoState,
  meal: Meal,
  requestedAt: Instant,
  reason: CancellationReason
) {
  return calculateCancellation({
    mealValue: meal.price.total,
    paid: mealPaid(state, meal.id) - mealRefunded(state, meal.id),
    daysLeft: daysBetween(requestedAt, meal.startsAt),
    noShow: reason === CANCELLATION_REASON.NoShow,
    settings: termsOf(state, contractOfMeal(state, meal)),
  });
}

/**
 * UC-HD-06: cancels some or all unserved meals. The tier follows the request time; a no-show
 * keeps the deposit. Unissued reservations are released and the meal's assignments removed.
 */
export function cancelMeals(
  state: DemoState,
  input: {
    mealIds: string[];
    requestedAt: Instant;
    reason: CancellationReason;
    note: string;
  },
  ctx: Context
): ActionOutcome {
  if (!input.mealIds.length) return fail("Chọn ít nhất một bữa.");
  const meals = input.mealIds.map((id) =>
    state.meals.find((meal) => meal.id === id)
  );
  if (meals.some((meal) => !meal || !CANCELLABLE.includes(meal.status))) {
    return fail("Chỉ hủy được bữa chưa bắt đầu phục vụ.");
  }
  if (isBefore(ctx.now, input.requestedAt)) {
    return fail("Thời điểm yêu cầu không được ở tương lai.");
  }
  if (
    input.reason === CANCELLATION_REASON.NoShow &&
    meals.some((meal) => isBefore(ctx.now, (meal as Meal).startsAt))
  ) {
    return fail("Chỉ ghi khách vắng mặt khi đã đến giờ bắt đầu bữa.");
  }
  const ids = new Set(input.mealIds);
  const cancellations = (meals as Meal[]).map((meal) => ({
    id: newId(),
    mealId: meal.id,
    reason: input.reason,
    note: input.note.trim(),
    requestedAt: input.requestedAt,
    recordedBy: ctx.actor,
    ...previewCancellation(state, meal, input.requestedAt, input.reason),
  }));

  let after: DemoState = {
    ...state,
    cancellations: [...state.cancellations, ...cancellations],
    meals: state.meals.map((meal) =>
      ids.has(meal.id)
        ? {
            ...meal,
            status: MEAL_STATUS.Cancelled,
            statusUpdatedAt: ctx.now,
            statusUpdatedBy: ctx.actor,
          }
        : meal
    ),
    reservations: state.reservations.map((reservation) =>
      ids.has(reservation.mealId) && !reservation.issued
        ? { ...reservation, status: RESERVATION_STATUS.Released }
        : reservation
    ),
    staffAssignments: state.staffAssignments.filter(
      (assignment) => !ids.has(assignment.mealId)
    ),
    issues: state.issues.map((issue) =>
      ids.has(issue.mealId) && issue.status === EQUIPMENT_ISSUE_STATUS.Draft
        ? { ...issue, status: EQUIPMENT_ISSUE_STATUS.Cancelled }
        : issue
    ),
    addenda: state.addenda.map((addendum) =>
      ids.has(addendum.mealId) &&
      (addendum.status === ADDENDUM_STATUS.Pending ||
        addendum.status === ADDENDUM_STATUS.AwaitingExtraDeposit)
        ? { ...addendum, status: ADDENDUM_STATUS.Cancelled }
        : addendum
    ),
  };

  // Contract and order → CANCELLED once no meal is left (state diagram).
  for (const contract of after.contracts) {
    const meals = mealsOfContract(after, contract);
    if (
      !meals.some((meal) => ids.has(meal.id)) ||
      !meals.every((meal) => meal.status === MEAL_STATUS.Cancelled) ||
      (contract.status !== CONTRACT_STATUS.Active &&
        contract.status !== CONTRACT_STATUS.AwaitingConfirmationAndDeposit)
    ) {
      continue;
    }
    after = {
      ...after,
      contracts: replace(after.contracts, {
        ...contract,
        status: CONTRACT_STATUS.Cancelled,
      }),
      orders: after.orders.map((order) =>
        order.id === contract.orderId
          ? { ...order, status: ORDER_STATUS.Cancelled }
          : order
      ),
    };
  }
  return commit(state, after, ctx.now, undefined);
}

/* ------------------------------------------------------------------------ */
/* Addenda: UC-HD-05 and the meal amendment sequence.                       */
/* ------------------------------------------------------------------------ */

export function previewAddendum(
  state: DemoState,
  input: {
    mealId: string;
    servingTables: number;
    swap: { outDishId: string; inDishId: string } | null;
  },
  now: Instant
) {
  const meal = state.meals.find((item) => item.id === input.mealId);
  if (!meal) return { errors: ["Không tìm thấy bữa."], addendum: null };
  const settings = termsOf(state, contractOfMeal(state, meal));
  const errors: string[] = [];
  const daysLeft = daysBetween(now, meal.startsAt);
  const tablesChanged = input.servingTables !== meal.servingTables;
  const reductionLimit = Math.floor(
    meal.originalServingTables * settings.maximumTableReductionRate
  );
  if (!tablesChanged && !input.swap) errors.push("Chưa có nội dung thay đổi.");
  if (pendingAddendumOf(state, meal.id)) {
    errors.push("Bữa đang có một phụ lục chờ xử lý.");
  }
  if (tablesChanged && daysLeft < settings.tableChangeDeadlineDays) {
    errors.push(
      `Đổi số bàn cần còn ít nhất ${settings.tableChangeDeadlineDays} ngày.`
    );
  }
  if (meal.originalServingTables - input.servingTables > reductionLimit) {
    errors.push(
      `Chỉ giảm tối đa ${reductionLimit} bàn so với ${meal.originalServingTables} bàn ký ban đầu.`
    );
  }
  if (input.servingTables < settings.minimumServingTables) {
    errors.push("Số bàn ăn không hợp lệ.");
  }
  let dishes = meal.dishes;
  if (input.swap) {
    if (daysLeft < settings.dishChangeDeadlineDays) {
      errors.push(
        `Đổi món cần còn ít nhất ${settings.dishChangeDeadlineDays} ngày.`
      );
    }
    const incoming = state.dishes.find(
      (dish) => dish.id === input.swap?.inDishId && dish.active
    );
    if (!incoming || dishes.some((dish) => dish.dishId === incoming.id)) {
      errors.push("Món thay thế không hợp lệ.");
    } else {
      dishes = dishes.map((dish) =>
        dish.dishId === input.swap?.outDishId
          ? {
              dishId: incoming.id,
              name: incoming.name,
              unitPrice: incoming.price,
            }
          : dish
      );
    }
  }
  const resized = { ...meal, servingTables: input.servingTables, dishes };
  const totalAfter = priceFor(settings, resized, meal).total;
  const added = input.servingTables - meal.servingTables;
  if (added > 0) {
    const { shortages } = checkCapacity(state, [resized], now);
    errors.push(...shortages);
  }
  const tablesOnlyAfter = priceFor(
    settings,
    { ...meal, servingTables: input.servingTables },
    meal
  ).total;
  const extraDeposit =
    added > BUSINESS_RULES.extraDepositTableThreshold
      ? Math.round(
          (tablesOnlyAfter - meal.price.total) * BUSINESS_RULES.extraDepositRate
        )
      : 0;
  return {
    errors,
    addendum: {
      before: {
        servingTables: meal.servingTables,
        dishes: meal.dishes,
        total: meal.price.total,
      },
      after: { servingTables: input.servingTables, dishes, total: totalAfter },
      difference: totalAfter - meal.price.total,
      extraDeposit,
    },
  };
}

export function createAddendum(
  state: DemoState,
  input: {
    mealId: string;
    servingTables: number;
    swap: { outDishId: string; inDishId: string } | null;
  },
  ctx: Context
): ActionOutcome<{ addendumId: string }> {
  const meal = state.meals.find((item) => item.id === input.mealId);
  const contract = meal && contractOfMeal(state, meal);
  if (!meal || !contract || contract.status !== CONTRACT_STATUS.Active) {
    return fail("Chỉ lập phụ lục cho hợp đồng đang hiệu lực.");
  }
  if (meal.status !== MEAL_STATUS.Confirmed) {
    return fail("Chỉ sửa bữa đã xác nhận và chưa chuẩn bị.");
  }
  const preview = previewAddendum(state, input, ctx.now);
  if (preview.errors.length || !preview.addendum)
    return fail(...preview.errors);
  const addendum: Addendum = {
    id: newId(),
    number: nextCode("PL", state.addenda.length),
    contractId: contract.id,
    mealId: meal.id,
    ...preview.addendum,
    status: ADDENDUM_STATUS.Pending,
    createdBy: ctx.actor,
    createdAt: ctx.now,
  };
  return commit(
    state,
    { ...state, addenda: [...state.addenda, addendum] },
    ctx.now,
    { addendumId: addendum.id }
  );
}

/** Confirmation of an addendum: applied now, or after the extra deposit (UC-HD-05 steps 7–8). */
export function confirmAddendum(
  state: DemoState,
  input: ConfirmationInput & { addendumId: string },
  ctx: Context
): ActionOutcome {
  const addendum = state.addenda.find((item) => item.id === input.addendumId);
  if (!addendum || addendum.status !== ADDENDUM_STATUS.Pending) {
    return fail("Phụ lục không còn chờ xác nhận.");
  }
  if (input.method === CONFIRMATION_METHOD.Paper && !input.attachments.length) {
    return fail("Ký giấy cần ảnh bản đã ký.");
  }
  const confirmed: DemoState = {
    ...state,
    confirmations: [
      ...state.confirmations,
      {
        id: newId(),
        contractId: null,
        addendumId: addendum.id,
        method: input.method,
        accountPhone: input.accountPhone,
        signerName: input.signerName.trim(),
        signedAt: ctx.now,
        recordedBy: ctx.actor,
        attachments: input.attachments,
        version: 1,
      },
    ],
  };
  if (addendum.extraDeposit > 0) {
    return commit(
      state,
      {
        ...confirmed,
        addenda: replace(confirmed.addenda, {
          ...addendum,
          status: ADDENDUM_STATUS.AwaitingExtraDeposit,
        }),
      },
      ctx.now,
      undefined
    );
  }
  const applied = applyAddendumToMeal(confirmed, {
    ...addendum,
    createdAt: ctx.now,
  });
  if (!applied)
    return fail("Tài nguyên vừa bị chiếm, chưa áp dụng được phụ lục.");
  return commit(state, applied, ctx.now, undefined);
}

export function cancelAddendum(
  state: DemoState,
  addendumId: string,
  ctx: Context
): ActionOutcome {
  const addendum = state.addenda.find((item) => item.id === addendumId);
  if (
    !addendum ||
    (addendum.status !== ADDENDUM_STATUS.Pending &&
      addendum.status !== ADDENDUM_STATUS.AwaitingExtraDeposit)
  ) {
    return fail("Phụ lục không còn chờ xử lý.");
  }
  return commit(
    state,
    {
      ...state,
      addenda: replace(state.addenda, {
        ...addendum,
        status: ADDENDUM_STATUS.Cancelled,
      }),
    },
    ctx.now,
    undefined
  );
}

/* ------------------------------------------------------------------------ */
/* Operations: UC-VH-01, UC-NS-02, UC-KHO-06, UC-KHO-07.                    */
/* ------------------------------------------------------------------------ */

const NEXT_STAGE: Partial<Record<string, string>> = {
  [MEAL_STATUS.Confirmed]: MEAL_STATUS.Preparing,
  [MEAL_STATUS.Preparing]: MEAL_STATUS.Serving,
};

/** UC-VH-01: one step forward; a meal without issued equipment skips the count. */
export function advanceMeal(
  state: DemoState,
  mealId: string,
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === mealId);
  const contract = meal && contractOfMeal(state, meal);
  if (!meal || !contract) return fail("Không tìm thấy bữa.");
  if (contract.status !== CONTRACT_STATUS.Active) {
    return fail("Hợp đồng chưa có hiệu lực.");
  }
  const next =
    meal.status === MEAL_STATUS.Serving
      ? issueOf(state, meal.id)?.status === EQUIPMENT_ISSUE_STATUS.Issued
        ? MEAL_STATUS.AwaitingCount
        : MEAL_STATUS.AwaitingSettlement
      : NEXT_STAGE[meal.status];
  if (!next) return fail("Bữa không có bước tiến độ tiếp theo.");
  return commit(
    state,
    {
      ...state,
      meals: replace(state.meals, {
        ...meal,
        status: next as Meal["status"],
        statusUpdatedAt: ctx.now,
        statusUpdatedBy: ctx.actor,
      }),
    },
    ctx.now,
    undefined
  );
}

/** UC-KHO-06: ready stock moves to in use, once per meal. */
export function issueEquipment(
  state: DemoState,
  input: { mealId: string; lines: EquipmentIssueLine[] },
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === input.mealId);
  const contract = meal && contractOfMeal(state, meal);
  if (!meal || !contract || contract.status !== CONTRACT_STATUS.Active) {
    return fail("Chỉ xuất cho bữa của hợp đồng đang hiệu lực.");
  }
  if (
    meal.status !== MEAL_STATUS.Confirmed &&
    meal.status !== MEAL_STATUS.Preparing
  ) {
    return fail("Bữa không còn ở bước xuất dụng cụ.");
  }
  if (issueOf(state, meal.id)?.status === EQUIPMENT_ISSUE_STATUS.Issued) {
    return fail("Bữa đã xuất dụng cụ.");
  }
  const lines = input.lines.filter((line) => line.quantity > 0);
  if (!lines.length) {
    return fail("Chọn ít nhất một dụng cụ cần xuất.");
  }
  for (const line of lines) {
    const item = state.equipment.find(
      (type) => type.name === line.equipmentName
    );
    if (!item || line.quantity > item.ready) {
      return fail(`Không đủ ${line.equipmentName.toLowerCase()} sẵn sàng.`);
    }
  }
  const issued = new Set(lines.map((line) => line.equipmentName));
  return commit(
    state,
    {
      ...state,
      equipment: state.equipment.map((item) => {
        const line = lines.find((entry) => entry.equipmentName === item.name);
        return line
          ? {
              ...item,
              ready: item.ready - line.quantity,
              inUse: item.inUse + line.quantity,
            }
          : item;
      }),
      issues: [
        ...state.issues.filter((issue) => issue.mealId !== meal.id),
        {
          mealId: meal.id,
          status: EQUIPMENT_ISSUE_STATUS.Issued,
          lines,
          issuedAt: ctx.now,
          issuedBy: ctx.actor,
        },
      ],
      reservations: state.reservations.map((reservation) =>
        reservation.mealId === meal.id && issued.has(reservation.equipmentName)
          ? { ...reservation, issued: true }
          : reservation
      ),
    },
    ctx.now,
    undefined
  );
}

/** UC-KHO-07: good back to ready, damaged aside, lost leaves ownership; TS25 waives small loss. */
export function confirmCount(
  state: DemoState,
  input: {
    mealId: string;
    lines: CountLine[];
    counter: string;
    note: string;
    photos: string[];
  },
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === input.mealId);
  const issue = meal && issueOf(state, meal.id);
  if (!meal || !issue || issue.status !== EQUIPMENT_ISSUE_STATUS.Issued) {
    return fail("Bữa không có phiếu xuất chờ kiểm đếm.");
  }
  if (
    issue.lines.some(
      (line) =>
        !input.lines.some(
          (count) =>
            count.equipmentName === line.equipmentName &&
            count.issued === line.quantity
        )
    )
  ) {
    return fail("Biên bản phải có đủ mọi dòng của phiếu xuất.");
  }
  const problems = input.lines
    .map((line) => countLineProblem(line, state.businessSettings.values))
    .filter((problem) => problem !== null);
  if (problems.length) return fail(...problems);
  if (!input.counter.trim()) return fail("Nhập người kiểm đếm.");

  return commit(
    state,
    {
      ...state,
      equipment: state.equipment.map((item) => {
        const line = input.lines.find(
          (entry) => entry.equipmentName === item.name
        );
        return line
          ? {
              ...item,
              inUse: item.inUse - line.issued,
              ready: item.ready + line.good,
              damaged: item.damaged + line.damaged,
              owned: item.owned - line.lost,
            }
          : item;
      }),
      issues: state.issues.map((entry) =>
        entry.mealId === meal.id
          ? { ...entry, status: EQUIPMENT_ISSUE_STATUS.Counted }
          : entry
      ),
      countReports: [
        ...state.countReports.filter((report) => report.mealId !== meal.id),
        {
          mealId: meal.id,
          lines: input.lines,
          counter: input.counter.trim(),
          note: input.note.trim(),
          photos: input.photos,
          confirmedAt: ctx.now,
        },
      ],
      meals:
        meal.status === MEAL_STATUS.AwaitingCount
          ? replace(state.meals, {
              ...meal,
              status: MEAL_STATUS.AwaitingSettlement,
              statusUpdatedAt: ctx.now,
              statusUpdatedBy: ctx.actor,
            })
          : state.meals,
    },
    ctx.now,
    undefined
  );
}

export type AssignmentInput = {
  staffPhone: string;
  position: StaffPosition;
  task: string;
  startsAt: Instant;
  endsAt: Instant;
};

/** UC-NS-02 step 4: active staff, arrive TS18 early, no overlap, ≤ TS20 a day, ≥ TS21 rest. */
export function assignmentErrors(
  state: DemoState,
  mealId: string,
  rows: AssignmentInput[]
): string[] {
  const meal = state.meals.find((item) => item.id === mealId);
  if (!meal) return ["Không tìm thấy bữa."];
  const settings = state.businessSettings.values;
  const latestStart = staffWindow(meal, settings).startsAt;
  const others = state.staffAssignments.filter(
    (assignment) => assignment.mealId !== mealId
  );
  const errors: string[] = [];
  rows.forEach((row, index) => {
    const label = `Dòng ${index + 1}`;
    const member = state.staff.find((staff) => staff.phone === row.staffPhone);
    if (!member) {
      errors.push(`${label}: chọn nhân viên.`);
      return;
    }
    if (!member.active) {
      errors.push(`${label}: ${member.name} đã ngưng làm.`);
      return;
    }
    if (!isBefore(row.startsAt, row.endsAt)) {
      errors.push(`${label}: giờ kết thúc phải sau giờ bắt đầu.`);
      return;
    }
    if (isBefore(latestStart, row.startsAt)) {
      errors.push(
        `${label}: ${member.name} phải có mặt trước giờ tiệc ít nhất ${settings.staffArrivalBeforeHours} giờ.`
      );
    }
    const shifts = [
      ...others.filter((item) => item.staffPhone === row.staffPhone),
      ...rows.filter(
        (item, other) => other !== index && item.staffPhone === row.staffPhone
      ),
    ];
    if (shifts.some((shift) => overlaps(shift, row))) {
      errors.push(`${label}: ${member.name} bị trùng ca.`);
    }
    const day = row.startsAt.slice(0, 10);
    const hours = [...shifts, row]
      .filter((shift) => shift.startsAt.slice(0, 10) === day)
      .reduce(
        (sum, shift) => sum + hoursBetween(shift.startsAt, shift.endsAt),
        0
      );
    if (hours > settings.maximumWorkingHoursPerDay) {
      errors.push(
        `${label}: ${member.name} vượt ${settings.maximumWorkingHoursPerDay} giờ làm trong ngày.`
      );
    }
    const tooClose = shifts.some((shift) => {
      const gap = isBefore(shift.endsAt, row.startsAt)
        ? hoursBetween(shift.endsAt, row.startsAt)
        : hoursBetween(row.endsAt, shift.startsAt);
      return gap >= 0 && gap < settings.minimumRestHoursBetweenShifts;
    });
    if (tooClose) {
      errors.push(
        `${label}: ${member.name} cần nghỉ ít nhất ${settings.minimumRestHoursBetweenShifts} giờ giữa hai ca.`
      );
    }
  });
  return errors;
}

export function saveAssignments(
  state: DemoState,
  input: { mealId: string; rows: AssignmentInput[] },
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === input.mealId);
  if (
    !meal ||
    (meal.status !== MEAL_STATUS.Confirmed &&
      meal.status !== MEAL_STATUS.Preparing)
  ) {
    return fail("Chỉ phân công cho bữa đã xác nhận.");
  }
  const errors = assignmentErrors(state, input.mealId, input.rows);
  if (errors.length) return fail(...errors);
  return commit(
    state,
    {
      ...state,
      staffAssignments: [
        ...state.staffAssignments.filter(
          (assignment) => assignment.mealId !== input.mealId
        ),
        ...input.rows.map((row) => ({
          id: newId(),
          mealId: input.mealId,
          ...row,
          task: row.task.trim(),
        })),
      ],
    },
    ctx.now,
    undefined
  );
}

/* ------------------------------------------------------------------------ */
/* Review: UC-CS-01.                                                         */
/* ------------------------------------------------------------------------ */

export function recordReview(
  state: DemoState,
  input: { mealId: string; rating: number; comment: string },
  ctx: Context
): ActionOutcome {
  const meal = state.meals.find((item) => item.id === input.mealId);
  if (!meal || meal.status !== MEAL_STATUS.Completed) {
    return fail("Chỉ đánh giá bữa đã hoàn tất.");
  }
  if (state.reviews.some((review) => review.mealId === meal.id)) {
    return fail("Bữa này đã có đánh giá.");
  }
  if (!Number.isInteger(input.rating) || input.rating < 1 || input.rating > 5) {
    return fail("Chọn điểm từ 1 đến 5.");
  }
  return commit(
    state,
    {
      ...state,
      reviews: [
        ...state.reviews,
        {
          mealId: meal.id,
          rating: input.rating,
          comment: input.comment.trim(),
          enteredBy: ctx.actor,
          enteredAt: ctx.now,
        },
      ],
    },
    ctx.now,
    undefined
  );
}
