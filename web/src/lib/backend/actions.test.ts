import { describe, expect, it } from "vitest";

import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";
import { EQUIPMENT_BASIS } from "@/constants/equipment";
import { MENU_MODE } from "@/constants/booking";
import { ORDER_CHANNEL } from "@/constants/orders";
import { PAYMENT_METHOD } from "@/constants/payment";
import { STAFF_POSITION, STAFF_TYPE } from "@/constants/staffing";
import {
  CANCELLATION_REASON,
  CONFIRMATION_METHOD,
  CONTRACT_STATUS,
  MEAL_STATUS,
  ORDER_STATUS,
  PAYMENT_PURPOSE,
  RESERVATION_STATUS,
} from "@/constants/statuses";
import {
  EMPTY_BACKEND,
  NEW_BOOKING_MEAL,
  type BookingMeal,
  type DemoState,
} from "@/lib/demoStore";

import {
  acceptOrder,
  previewCancellation,
  advanceMeal,
  assignmentErrors,
  cancelMeals,
  closeSettlement,
  confirmContract,
  confirmCount,
  issueEquipment,
  receivePaymentNotice,
  reconcile,
  recordManualPayment,
  recordRefund,
  requestOnlinePayment,
  saveSurvey,
  submitOrder,
  type ActionOutcome,
  type Context,
} from "./actions";
import { addHours } from "./rules";
import { mealsOfOrder, requiredDeposit, settlementOf } from "./selectors";

const NOW = "2026-10-01T09:00:00+07:00";
const ctx = (now = NOW): Context => ({ now, actor: "Tư vấn Mai" });

const staff = (position: string, count: number) =>
  Array.from({ length: count }, (_, index) => ({
    name: `${position} ${index}`,
    phone: `09${position.length}${index}0000000`.slice(0, 10),
    type: STAFF_TYPE.Permanent,
    position: position as (typeof STAFF_POSITION)[keyof typeof STAFF_POSITION],
    active: true,
    hasAccount: false,
  }));

const BASE = {
  ...EMPTY_BACKEND,
  estimate: [],
  periodClosed: false,
  priceDecisions: {},
  dishes: ["Gỏi", "Súp", "Rau", "Cơm", "Cá", "Gà"].map((name, index) => ({
    id: `d${index}`,
    name,
    category: "main" as const,
    price: 100000 + index * 20000,
    description: "",
    active: true,
  })),
  menuSets: [],
  services: [],
  staff: [
    ...staff(STAFF_POSITION.Server, 6),
    ...staff(STAFF_POSITION.Cook, 6),
    ...staff(STAFF_POSITION.Driver, 4),
  ],
  staffAccounts: [],
  ingredients: [],
  recipes: {},
  purchases: [],
  equipment: [
    {
      name: "Đĩa",
      unit: "chiếc",
      basis: EQUIPMENT_BASIS.Person,
      rate: 1,
      reserve: 0.1,
      minimum: 50,
      compensation: 50000,
      purchasePrice: 30000,
      owned: 300,
      ready: 300,
      inUse: 0,
      damaged: 0,
    },
  ],
  equipmentPurchases: [],
  mediaUploads: {},
  bookingContact: { name: "", phone: "", note: "" },
  bookingSubmissionKey: null,
  businessSettings: {
    values: DEFAULT_BUSINESS_SETTINGS,
    effectiveAt: null,
    updatedBy: null,
  },
} satisfies DemoState;

const booking = (date: string, tables: number): BookingMeal => ({
  ...NEW_BOOKING_MEAL,
  name: `Tiệc ${date}`,
  eventType: "Tiệc gia đình",
  date,
  startTime: "11:00",
  endTime: "14:00",
  address: "12 Lê Lợi, Quận 1",
  servingTables: tables,
  setupTables: 10,
  mode: MENU_MODE.Custom,
  dishIds: ["d0", "d1", "d2", "d3", "d4", "d5"],
});

function run<T>(state: DemoState, outcome: ActionOutcome<T>) {
  if (!outcome.ok) throw new Error(outcome.errors.join("; "));
  return { state: { ...state, ...outcome.patch }, value: outcome.value };
}

function surveyAll(state: DemoState, orderId: string) {
  return mealsOfOrder(state, orderId).reduce(
    (current, meal) =>
      run(
        current,
        saveSurvey(
          current,
          {
            mealId: meal.id,
            distanceKm: 8,
            answers: [{ question: "Nguồn điện", answer: "Có" }],
            notes: "",
            equipmentStartsAt: addHours(meal.startsAt, -3),
            equipmentEndsAt: addHours(meal.endsAt, 12),
            plannedStaffByPosition: {},
            surcharge: 0,
            surchargeReason: "",
          },
          ctx()
        )
      ).state,
    state
  );
}

function acceptedOrder(meals: BookingMeal[], state: DemoState = BASE) {
  const submitted = run(
    state,
    submitOrder(
      state,
      {
        contact: { name: "Nguyễn Thị Lan", phone: "0901234567", note: "" },
        meals,
        channel: ORDER_CHANNEL.Online,
        submissionKey: crypto.randomUUID(),
      },
      ctx()
    )
  );
  const order = submitted.state.orders.at(-1)!;
  const surveyed = surveyAll(submitted.state, order.id);
  const accepted = run(surveyed, acceptOrder(surveyed, order.id, ctx()));
  return { state: accepted.state, orderId: order.id };
}

function activate(state: DemoState) {
  const contract = state.contracts.at(-1)!;
  let next = run(
    state,
    confirmContract(
      state,
      {
        contractId: contract.id,
        method: CONFIRMATION_METHOD.Online,
        signerName: "Nguyễn Thị Lan",
        accountPhone: "0901234567",
        attachments: [],
      },
      ctx()
    )
  ).state;
  const requested = run(
    next,
    requestOnlinePayment(
      next,
      {
        contractId: contract.id,
        purpose: PAYMENT_PURPOSE.Deposit,
        amount: requiredDeposit(next, contract),
        mealId: null,
        addendumId: null,
      },
      ctx()
    )
  );
  next = requested.state;
  const pending = next.transactions.at(-1)!;
  return run(
    next,
    receivePaymentNotice(
      next,
      {
        reference: pending.reference,
        providerTransactionId: "BANK-1",
        amount: pending.amount,
        succeeded: true,
      },
      ctx()
    )
  ).state;
}

describe("order acceptance", () => {
  it("returns the first order when a submission is resent", () => {
    const meals = [booking("20/11/2026", 20)];
    const input = {
      contact: { name: "Lan", phone: "0901234567", note: "" },
      meals,
      channel: ORDER_CHANNEL.Online,
      submissionKey: "same-key",
    };
    const first = run(BASE, submitOrder(BASE, input, ctx()));
    const again = submitOrder(first.state, input, ctx());
    expect(again.ok && again.value.code).toBe(first.value.code);
    expect(again.ok && again.patch).toEqual({});
  });

  it("needs a survey of every meal before accepting", () => {
    const submitted = run(
      BASE,
      submitOrder(
        BASE,
        {
          contact: { name: "Lan", phone: "0901234567", note: "" },
          meals: [booking("20/11/2026", 20)],
          channel: ORDER_CHANNEL.Online,
          submissionKey: null,
        },
        ctx()
      )
    );
    const outcome = acceptOrder(
      submitted.state,
      submitted.state.orders[0].id,
      ctx()
    );
    expect(outcome.ok).toBe(false);
  });

  it("reserves temporarily and issues the contract on acceptance", () => {
    const { state, orderId } = acceptedOrder([booking("20/11/2026", 20)]);
    const contract = state.contracts[0];
    expect(state.orders[0].status).toBe(ORDER_STATUS.Accepted);
    expect(contract.status).toBe(
      CONTRACT_STATUS.AwaitingConfirmationAndDeposit
    );
    expect(contract.depositDeadline).toBe(addHours(NOW, 24));
    expect(state.reservations).toMatchObject([
      { quantity: 220, status: RESERVATION_STATUS.Temporary },
    ]);
    expect(mealsOfOrder(state, orderId)[0].status).toBe(MEAL_STATUS.Planned);
  });

  it("refuses an overlapping order once the stock is held", () => {
    const first = acceptedOrder([booking("20/11/2026", 20)]);
    const outcome = (() => {
      try {
        return acceptedOrder([booking("20/11/2026", 10)], first.state);
      } catch (error) {
        return (error as Error).message;
      }
    })();
    expect(outcome).toContain("Thiếu");
  });

  it("checks meals of the same order together", () => {
    const outcome = (() => {
      try {
        return acceptedOrder([
          booking("20/11/2026", 20),
          booking("20/11/2026", 10),
        ]);
      } catch (error) {
        return (error as Error).message;
      }
    })();
    expect(outcome).toContain("Thiếu");
  });
});

describe("contract terms", () => {
  it("keeps the deposit and refund terms the contract was issued with", () => {
    const { state } = acceptedOrder([booking("20/11/2026", 20)]);
    const contract = state.contracts[0];
    const meal = mealsOfOrder(state, contract.orderId)[0];
    const before = requiredDeposit(state, contract);
    const changed: DemoState = {
      ...state,
      businessSettings: {
        values: {
          ...DEFAULT_BUSINESS_SETTINGS,
          minimumDepositRate: 0.8,
          depositRefundTiers: [{ minimumDays: 0, refundRate: 1 }],
        },
        effectiveAt: NOW,
        updatedBy: "Quản lý",
      },
    };
    expect(contract.terms).toEqual(DEFAULT_BUSINESS_SETTINGS);
    expect(requiredDeposit(changed, contract)).toBe(before);
    expect(
      previewCancellation(
        changed,
        meal,
        "2026-11-10T09:00:00+07:00",
        CANCELLATION_REASON.Request
      ).rate
    ).toBe(0);
  });
});

describe("activation and expiry", () => {
  it("activates once confirmed and the deposit arrives, ignoring a repeated notice", () => {
    const { state } = acceptedOrder([booking("20/11/2026", 20)]);
    const active = activate(state);
    expect(active.contracts[0].status).toBe(CONTRACT_STATUS.Active);
    expect(active.meals[0].status).toBe(MEAL_STATUS.Confirmed);
    expect(active.reservations[0].status).toBe(RESERVATION_STATUS.Confirmed);

    const pending = active.transactions[0];
    const again = receivePaymentNotice(
      active,
      {
        reference: pending.reference,
        providerTransactionId: "BANK-1",
        amount: pending.amount,
        succeeded: true,
      },
      ctx()
    );
    expect(again.ok && again.patch).toEqual({});
  });

  it("expires after TS06, cancels the meals and releases the stock", () => {
    const { state } = acceptedOrder([booking("20/11/2026", 20)]);
    const later = reconcile(state, addHours(NOW, 25));
    expect(later.contracts[0].status).not.toBe(
      CONTRACT_STATUS.AwaitingConfirmationAndDeposit
    );
    expect(later.orders[0].status).toBe(ORDER_STATUS.Expired);
    expect(later.meals[0].status).toBe(MEAL_STATUS.Cancelled);
    expect(later.reservations[0].status).toBe(RESERVATION_STATUS.Released);
  });

  it("keeps money that arrives late for a refund", () => {
    const { state } = acceptedOrder([booking("20/11/2026", 20)]);
    const contract = state.contracts[0];
    const later = reconcile(state, addHours(NOW, 25));
    const paid = run(
      later,
      recordManualPayment(
        later,
        {
          contractId: contract.id,
          purpose: PAYMENT_PURPOSE.Deposit,
          method: PAYMENT_METHOD.Cash,
          amount: 1000000,
          occurredAt: addHours(NOW, 26),
          voucher: "PT-1",
          evidence: [],
          allocations: [{ mealId: later.meals[0].id, amount: 1000000 }],
          addendumId: null,
        },
        ctx(addHours(NOW, 26))
      )
    ).state;
    expect(settlementOf(paid, paid.meals[0]).balance).toBe(-1000000);
    expect(paid.contracts[0].status).toBe(CONTRACT_STATUS.Expired);
  });
});

describe("cancellation and settlement", () => {
  it("refunds a cancelled meal and closes its settlement at zero", () => {
    const accepted = acceptedOrder([
      booking("20/11/2026", 20),
      booking("21/11/2026", 10),
    ]);
    const active = activate(accepted.state);
    const second = active.meals[1];
    const cancelAt = "2026-11-01T11:00:00+07:00";
    const cancelled = run(
      active,
      cancelMeals(
        active,
        {
          mealIds: [second.id],
          requestedAt: cancelAt,
          reason: CANCELLATION_REASON.Request,
          note: "Đổi kế hoạch",
        },
        ctx(cancelAt)
      )
    ).state;
    const cancellation = cancelled.cancellations[0];
    expect(cancellation.rate).toBe(0.5);
    expect(cancelled.contracts[0].status).toBe(CONTRACT_STATUS.Active);
    expect(
      cancelled.reservations.find((item) => item.mealId === second.id)?.status
    ).toBe(RESERVATION_STATUS.Released);

    const refunded = run(
      cancelled,
      recordRefund(
        cancelled,
        {
          contractId: cancelled.contracts[0].id,
          method: PAYMENT_METHOD.BankTransfer,
          occurredAt: cancelAt,
          evidence: ["receipt.jpg"],
          allocations: [{ mealId: second.id, amount: cancellation.refund }],
        },
        ctx(cancelAt)
      )
    ).state;
    expect(refunded.settlements.map((item) => item.mealId)).toEqual([
      second.id,
    ]);
  });

  it("runs a served meal through issue, count and settlement to completion", () => {
    const accepted = acceptedOrder([booking("20/11/2026", 20)]);
    let state = activate(accepted.state);
    const meal = state.meals[0];
    const day = "2026-11-20T08:00:00+07:00";

    state = run(state, advanceMeal(state, meal.id, ctx(day))).state;
    state = run(
      state,
      issueEquipment(
        state,
        { mealId: meal.id, lines: [{ equipmentName: "Đĩa", quantity: 220 }] },
        ctx(day)
      )
    ).state;
    expect(state.equipment[0]).toMatchObject({ ready: 80, inUse: 220 });

    state = run(state, advanceMeal(state, meal.id, ctx(day))).state;
    state = run(state, advanceMeal(state, meal.id, ctx(day))).state;
    expect(state.meals[0].status).toBe(MEAL_STATUS.AwaitingCount);

    state = run(
      state,
      confirmCount(
        state,
        {
          mealId: meal.id,
          counter: "Thủ kho Bình",
          note: "",
          photos: [],
          lines: [
            {
              equipmentName: "Đĩa",
              issued: 220,
              good: 216,
              damaged: 2,
              lost: 2,
              customerLiable: 4,
              compensationPrice: 50000,
            },
          ],
        },
        ctx(day)
      )
    ).state;
    expect(state.equipment[0]).toMatchObject({
      owned: 298,
      ready: 296,
      inUse: 0,
      damaged: 2,
    });
    expect(state.meals[0].status).toBe(MEAL_STATUS.AwaitingSettlement);

    const settlement = settlementOf(state, state.meals[0]);
    expect(settlement.compensation).toBe(200000);
    state = run(
      state,
      recordManualPayment(
        state,
        {
          contractId: state.contracts[0].id,
          purpose: PAYMENT_PURPOSE.Settlement,
          method: PAYMENT_METHOD.Cash,
          amount: settlement.balance,
          occurredAt: day,
          voucher: "PT-2",
          evidence: [],
          allocations: [{ mealId: meal.id, amount: settlement.balance }],
          addendumId: null,
        },
        ctx(day)
      )
    ).state;
    state = run(state, closeSettlement(state, meal.id, ctx(day))).state;
    expect(state.meals[0].status).toBe(MEAL_STATUS.Completed);
    expect(state.contracts[0].status).toBe(CONTRACT_STATUS.Completed);
  });

  it("skips the count when no equipment was issued", () => {
    const accepted = acceptedOrder([booking("20/11/2026", 20)]);
    let state = activate(accepted.state);
    const meal = state.meals[0];
    for (let step = 0; step < 3; step += 1) {
      state = run(state, advanceMeal(state, meal.id, ctx())).state;
    }
    expect(state.meals[0].status).toBe(MEAL_STATUS.AwaitingSettlement);
  });

  it("rejects issuing an empty equipment slip with all zero quantities", () => {
    const accepted = acceptedOrder([booking("20/11/2026", 20)]);
    const state = activate(accepted.state);
    const meal = state.meals[0];
    const outcome = issueEquipment(
      state,
      { mealId: meal.id, lines: [{ equipmentName: "Đĩa", quantity: 0 }] },
      ctx()
    );
    expect(outcome.ok).toBe(false);
  });
});

describe("staffing", () => {
  it("requires arriving TS18 early and no overlapping shifts", () => {
    const accepted = acceptedOrder([booking("20/11/2026", 20)]);
    const state = activate(accepted.state);
    const meal = state.meals[0];
    const phone = state.staff[0].phone;
    expect(
      assignmentErrors(state, meal.id, [
        {
          staffPhone: phone,
          position: STAFF_POSITION.Server,
          task: "",
          startsAt: "2026-11-20T10:00:00+07:00",
          endsAt: "2026-11-20T15:00:00+07:00",
        },
      ])
    ).toEqual([expect.stringContaining("có mặt trước")]);
    expect(
      assignmentErrors(state, meal.id, [
        {
          staffPhone: phone,
          position: STAFF_POSITION.Server,
          task: "",
          startsAt: "2026-11-20T08:00:00+07:00",
          endsAt: "2026-11-20T15:00:00+07:00",
        },
      ])
    ).toEqual([]);
  });
});
