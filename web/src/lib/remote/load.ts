// Fills the in-memory store from Spring. Every record on screen comes from here.
import { ROLE, type Role } from "@/constants/roles";
import { DEFAULT_BUSINESS_SETTINGS } from "@/constants/settings";
import {
  CONTRACT_STATUS,
  MEAL_SETTLEMENT_STATUS,
  MEAL_STATUS,
  PAYMENT_KIND,
  PAYMENT_PURPOSE,
  type ContractStatus,
} from "@/constants/statuses";
import { listStaff, listStaffAssignments } from "@/lib/api/staffing";
import { getMeal, getOrder, listMeals, listOrders } from "@/lib/api/booking";
import {
  listDishCategories,
  getRecipe,
  listDishes,
  listIngredients,
  listMenuSets,
  listServices,
} from "@/lib/api/catalog";
import {
  getContract,
  getSettlement,
  listAddenda,
  listCancellationRequests,
  listContracts,
} from "@/lib/api/contracts";
import {
  getEquipmentCount,
  listEquipmentIssues,
  listEquipmentStock,
  listEquipmentTypes,
} from "@/lib/api/equipment";
import { ApiError } from "@/lib/api/error";
import { fetchAllPages, MAX_PAGE_SIZE } from "@/lib/api/pages";
import { listTransactions } from "@/lib/api/payments";
import { getMealReview } from "@/lib/api/reporting";
import type { components } from "@/lib/api/schema";
import {
  getBookingPolicy,
  getBusinessSettings,
  getOperationalPolicy,
} from "@/lib/api/settings";
import { instantOf } from "@/lib/backend/rules";
import type { MediaKey } from "@/lib/media";
import type {
  Addendum,
  Contract,
  DocumentConfirmation,
  IssuedMeal,
  Meal,
  MealPrice,
  Order,
} from "@/lib/backend/types";
import type { DemoState } from "@/lib/demoStore";
import type { Session } from "@/lib/session";

type Schemas = components["schemas"];

const DAY_MS = 864e5;

const size = MAX_PAGE_SIZE;

/** A date-only query value, this many days from today. */
const day = (offset: number) =>
  new Date(Date.now() + offset * DAY_MS).toISOString().slice(0, 10);

const at = (value: string | undefined) =>
  value ? instantOf(new Date(value)) : "";

const atOrNull = (value: string | undefined) => (value ? at(value) : null);

// The API names who acted only by account id, which most roles cannot look up,
// so the "by whom" fields stay empty and screens leave them out.

/** A record the signed-in role may not read, or that does not exist yet, is simply absent. */
async function optional<T>(request: Promise<T>, fallback: T): Promise<T> {
  try {
    return await request;
  } catch (error) {
    if (error instanceof ApiError && [403, 404].includes(error.status)) {
      return fallback;
    }
    throw error;
  }
}

const all = <T>(
  page: (page: number) => Promise<{ items?: T[]; hasNext?: boolean }>
) => optional(fetchAllPages(page), [] as T[]);

const toPrice = (price: Schemas["PriceBreakdown"] | undefined): MealPrice => ({
  dishAmount: price?.dishAmount ?? 0,
  serviceAmount: price?.serviceAmount ?? 0,
  deliveryFee: price?.deliveryFee ?? 0,
  surcharge: price?.surcharge ?? 0,
  taxRate: price?.taxRate ?? 0,
  taxAmount: price?.taxAmount ?? 0,
  roundingDifference: price?.roundingDifference ?? 0,
  total: price?.total ?? 0,
});

const toMealServices = (services: Schemas["MealServiceView"][] | undefined) =>
  (services ?? []).map((service) => ({
    serviceId: service.serviceId ?? "",
    name: service.nameSnapshot ?? "",
    unit: service.unitSnapshot ?? "",
    quantity: service.quantity ?? 0,
    unitPrice: service.unitPriceSnapshot ?? 0,
  }));

const toMealDishes = (dishes: Schemas["MealDishView"][] | undefined) =>
  (dishes ?? []).map((dish) => ({
    dishId: dish.dishId ?? "",
    name: dish.dishNameSnapshot ?? "",
    unitPrice: dish.standardUnitPriceSnapshot ?? 0,
  }));

function toMeal(view: Schemas["MealView"]): Meal {
  const survey = view.survey;
  return {
    id: view.id ?? "",
    orderId: view.orderId ?? "",
    // The API has no meal name; booking keeps it in the meal's notes.
    name: view.notes ?? "",
    eventType: view.eventType ?? "",
    address: view.address ?? "",
    startsAt: at(view.startsAt),
    endsAt: at(view.endsAt),
    equipmentStartsAt: atOrNull(view.equipmentStartsAt),
    equipmentEndsAt: atOrNull(view.equipmentEndsAt),
    originalServingTables: view.originalServingTables ?? 0,
    servingTables: view.servingTables ?? 0,
    setupTables: view.setupTables ?? 0,
    plannedStaffByPosition: view.plannedStaffByPosition ?? {},
    menuSetName: null,
    dishes: toMealDishes(view.dishes),
    services: toMealServices(view.services),
    surcharge: survey?.agreedSurcharge ?? 0,
    surchargeReason: survey?.surchargeReason ?? "",
    survey: survey
      ? {
          distanceKm: survey.distanceKm ?? 0,
          answers: (survey.answers ?? []).map(({ question, answer }) => ({
            question,
            answer,
          })),
          notes: survey.notes ?? "",
          recordedBy: "",
          recordedAt: at(survey.recordedAt),
        }
      : null,
    compensationPrices: {},
    price: toPrice(view.price),
    status: view.status ?? MEAL_STATUS.Planned,
    statusUpdatedBy: null,
    statusUpdatedAt: atOrNull(view.statusUpdatedAt),
  };
}

const toIssuedMeal = (
  snapshot: Schemas["ContractMealSnapshot"]
): IssuedMeal => ({
  id: snapshot.mealId ?? "",
  eventType: snapshot.eventType ?? "",
  address: snapshot.address ?? "",
  startsAt: at(snapshot.startsAt),
  endsAt: at(snapshot.endsAt),
  servingTables: snapshot.servingTables ?? 0,
  setupTables: snapshot.setupTables ?? 0,
  dishes: toMealDishes(snapshot.dishes),
  services: toMealServices(snapshot.services),
  price: toPrice(snapshot.price),
  surchargeReason: snapshot.price?.surchargeReason ?? "",
  compensations: (snapshot.compensationPrices ?? []).map((price) => ({
    equipmentName: price.nameSnapshot ?? "",
    unitPrice: price.unitPriceSnapshot ?? 0,
  })),
});

const toOrder = (view: Schemas["OrderView"]): Order => ({
  id: view.id ?? "",
  code: view.code ?? "",
  customerName: view.customer?.name ?? "",
  customerPhone: view.customer?.phone ?? "",
  channel: view.channel ?? "ONLINE",
  status: view.status ?? "PENDING",
  note: view.notes ?? "",
  createdAt: at(view.createdAt),
  createdBy: "",
  submissionKey: null,
  rejectionReason: view.rejectionReason ?? null,
});

const toConfirmation = (
  view: Schemas["ConfirmationView"],
  owner: { contractId: string | null; addendumId: string | null },
  version: string
): DocumentConfirmation => ({
  id: view.id ?? "",
  ...owner,
  method: view.method ?? "ONLINE",
  accountPhone: null,
  signerName: view.signerName ?? "",
  signedAt: at(view.signedAt),
  recordedBy: "",
  attachments: [],
  version,
});

async function loadCatalog(staff: boolean) {
  const [categories, dishes, menuSets, services] = await Promise.all([
    all((page) =>
      listDishCategories({ active: staff ? undefined : true, page, size })
    ),
    all((page) =>
      listDishes({ available: staff ? undefined : true, page, size })
    ),
    all((page) =>
      listMenuSets({ available: staff ? undefined : true, page, size })
    ),
    all((page) =>
      listServices({ active: staff ? undefined : true, page, size })
    ),
  ]);
  return {
    categories: categories.map((category) => ({
      id: category.id ?? "",
      name: category.name ?? "",
    })),
    dishes: dishes.map((dish) => ({
      id: dish.id ?? "",
      category: dish.categoryId ?? "",
      name: dish.name ?? "",
      description: dish.description ?? "",
      price: dish.standardPrice ?? 0,
      imageKey: (dish.imageUrl ?? dish.externalImageUrl) as
        MediaKey | undefined,
      imageId: dish.imageId,
      externalImageUrl: dish.externalImageUrl,
      active: dish.available ?? true,
    })),
    menuSets: menuSets.map((set) => ({
      id: set.id ?? "",
      name: set.name ?? "",
      description: set.description ?? "",
      dishIds: (set.dishes ?? []).map((dish) => dish.id ?? ""),
      imageDishId: set.dishes?.find((dish) => dish.imageUrl)?.id ?? "",
      active: set.available ?? true,
    })),
    services: services.map((service) => ({
      id: service.id ?? "",
      name: service.name ?? "",
      unit: service.unit ?? "",
      price: service.unitPrice ?? 0,
      description: service.description ?? "",
      active: service.active ?? true,
    })),
  };
}

// One request per dish, so each recipe is fetched once and not on every screen.
const recipeViews = new Map<
  string,
  Awaited<ReturnType<typeof getRecipe>> | undefined
>();

/** Drops one cached recipe after it is saved, or all of them on an account change. */
export function forgetRecipes(dishId?: string) {
  if (dishId) recipeViews.delete(dishId);
  else recipeViews.clear();
}

async function loadRecipes(dishes: { id: string }[]) {
  const views = await Promise.all(
    dishes.map(async ({ id }) => {
      if (!recipeViews.has(id)) {
        recipeViews.set(id, await optional(getRecipe(id), undefined));
      }
      return recipeViews.get(id);
    })
  );
  return Object.fromEntries(
    views.flatMap((view) =>
      view?.dishId
        ? [
            [
              view.dishId,
              (view.lines ?? []).map((line) => ({
                ingredient: line.ingredientName ?? "",
                quantity: line.standardQuantity ?? 0,
              })),
            ],
          ]
        : []
    )
  );
}

async function loadPeople(staff: boolean, roles: readonly Role[]) {
  if (!staff) return { staff: [], equipment: [], ingredients: [] };
  const may = (...allowed: Role[]) =>
    roles.includes(ROLE.BranchManager) ||
    allowed.some((role) => roles.includes(role));
  const [members, types, stock, ingredients] = await Promise.all([
    may(ROLE.HrManager) ? all((page) => listStaff({ page, size })) : [],
    may(ROLE.Consultant, ROLE.Storekeeper)
      ? all((page) => listEquipmentTypes({ page, size }))
      : [],
    may(ROLE.Storekeeper, ROLE.Consultant, ROLE.Accountant)
      ? all((page) => listEquipmentStock({ page, size }))
      : [],
    may(ROLE.Storekeeper, ROLE.Accountant)
      ? all((page) => listIngredients({ page, size }))
      : [],
  ]);
  const stockOf = new Map(
    stock.map((row) => [row.equipmentTypeId, row] as const)
  );
  const typeIds = new Set([
    ...types.map((type) => type.id),
    ...stock.map((row) => row.equipmentTypeId),
  ]);
  return {
    staff: members.map((member) => ({
      id: member.id ?? "",
      name: member.name ?? "",
      phone: member.phone ?? "",
      type: member.type ?? "TEMPORARY",
      position: member.position ?? "SERVER",
      active: member.active ?? true,
      hasAccount: false,
    })),
    equipment: [...typeIds].map((id) => {
      const type = types.find((item) => item.id === id);
      const row = stockOf.get(id);
      return {
        id: id ?? "",
        name: type?.name ?? row?.name ?? "",
        unit: type?.unit ?? row?.unit ?? "",
        basis: type?.basis ?? ("MANUAL" as const),
        rate: type?.rate ?? null,
        reserve: type?.reserveRate ?? null,
        minimum: type?.minimumQuantity ?? row?.minimumQuantity ?? 0,
        compensation: type?.compensationUnitPrice ?? 0,
        purchasePrice: 0,
        owned: row?.ownedQuantity ?? 0,
        ready: row?.readyQuantity ?? 0,
        inUse: row?.inUseQuantity ?? 0,
        damaged: row?.damagedQuantity ?? 0,
      };
    }),
    ingredients: ingredients.map((item) => ({
      id: item.id ?? "",
      name: item.name ?? "",
      unit: item.standardUnit ?? "",
      price: item.currentPrice ?? 0,
      usedIn: "",
    })),
  };
}

async function loadBooking(roles: readonly Role[], customer: boolean) {
  const may = (...allowed: Role[]) =>
    customer ||
    roles.includes(ROLE.BranchManager) ||
    allowed.some((role) => roles.includes(role));

  const orderViews = may(ROLE.Consultant, ROLE.Accountant)
    ? await Promise.all(
        (await all((page) => listOrders({ page, size }))).map((summary) =>
          getOrder(summary.id ?? "")
        )
      )
    : [];
  const contractViews = may(ROLE.Consultant, ROLE.Accountant)
    ? await Promise.all(
        (await all((page) => listContracts({ page, size }))).map((summary) =>
          getContract(summary.id ?? "")
        )
      )
    : [];

  const orders = orderViews.map(toOrder);
  let meals = orderViews.flatMap((order) => (order.meals ?? []).map(toMeal));
  const stubContracts: Contract[] = [];

  // Storekeepers and HR cannot read orders or contracts, only meals.
  if (!orderViews.length && !customer) {
    const summaries = await all((page) =>
      listMeals({
        from: day(-180),
        to: day(180),
        page,
        size,
      })
    );
    meals = (
      await Promise.all(summaries.map((meal) => getMeal(meal.id ?? "")))
    ).map(toMeal);
    for (const summary of summaries) {
      if (!summary.contractId) continue;
      stubContracts.push({
        id: summary.contractId,
        number: "",
        orderId: summary.orderId ?? "",
        version: "",
        issuedAt: "",
        depositDeadline: "",
        issuedTotal: 0,
        status: CONTRACT_STATUS.Active,
      });
    }
  }

  const contracts: Contract[] = contractViews.length
    ? contractViews.map((view) => ({
        id: view.id ?? "",
        number: view.number ?? "",
        orderId: view.orderId ?? "",
        version: view.contentVersion ?? "",
        issuedAt: at(view.issuedAt),
        depositDeadline: at(view.depositDeadline),
        issuedTotal: view.originalTotalValue ?? 0,
        requiredDeposit: view.requiredDeposit,
        termsText: view.termsSnapshot,
        terms: view.policySnapshot,
        customerAddress: view.customerAddress,
        issuedMeals: (view.issuedMeals ?? []).map(toIssuedMeal),
        status: (view.status ?? "") as ContractStatus,
      }))
    : stubContracts;

  for (const view of contractViews) {
    for (const snapshot of view.issuedMeals ?? []) {
      const meal = meals.find((item) => item.id === snapshot.mealId);
      if (!meal) continue;
      meal.compensationPrices = Object.fromEntries(
        (snapshot.compensationPrices ?? []).map((price) => [
          price.nameSnapshot ?? "",
          price.unitPriceSnapshot ?? 0,
        ])
      );
    }
  }

  const confirmations = contractViews.flatMap((view) =>
    view.confirmation
      ? [
          toConfirmation(
            view.confirmation,
            { contractId: view.id ?? "", addendumId: null },
            view.contentVersion ?? ""
          ),
        ]
      : []
  );

  const addenda: Addendum[] = [];
  const transactions: DemoState["transactions"] = [];
  await Promise.all(
    contractViews.map(async (view) => {
      const contractId = view.id ?? "";
      const [addendumViews, payments] = await Promise.all([
        all((page) => listAddenda(contractId, { page, size })),
        all((page) => listTransactions(contractId, { page, size })),
      ]);
      for (const item of addendumViews) {
        const content = (side: Schemas["AddendumMealContent"] | undefined) => ({
          servingTables: side?.servingTables ?? 0,
          dishes: toMealDishes(side?.dishes),
          total: side?.price?.total ?? 0,
        });
        addenda.push({
          id: item.id ?? "",
          number: item.number ?? "",
          contractId,
          mealId: item.mealId ?? "",
          contentVersion: item.contentVersion ?? "",
          before: content(item.before),
          after: content(item.after),
          difference: item.difference ?? 0,
          extraDeposit: item.extraDeposit ?? 0,
          status: item.status ?? "PENDING",
          createdBy: "",
          createdAt: at(item.createdAt),
        });
        if (item.confirmation) {
          confirmations.push(
            toConfirmation(
              item.confirmation,
              { contractId: null, addendumId: item.id ?? "" },
              item.contentVersion ?? ""
            )
          );
        }
      }
      for (const payment of payments) {
        const allocations = payment.allocations ?? [];
        transactions.push({
          id: payment.id ?? "",
          contractId,
          kind: payment.type ?? PAYMENT_KIND.Payment,
          purpose:
            payment.type === PAYMENT_KIND.Refund
              ? PAYMENT_PURPOSE.Refund
              : allocations.some((item) => item.requiredDepositPortion)
                ? PAYMENT_PURPOSE.Deposit
                : PAYMENT_PURPOSE.Settlement,
          method: payment.method ?? "CASH",
          amount: payment.amount ?? 0,
          status: payment.status ?? "PENDING",
          reference: payment.referenceCode ?? "",
          providerTransactionId: null,
          addendumId: null,
          createdAt: at(payment.occurredAt),
          occurredAt: atOrNull(payment.occurredAt),
          expiresAt: null,
          recordedBy: null,
          evidence: [],
          allocations: allocations.map((item) => ({
            mealId: item.mealId ?? "",
            amount: item.amount ?? 0,
          })),
        });
      }
    })
  );

  const cancellations: DemoState["cancellations"] = [];
  await Promise.all(
    contracts
      .filter((contract) => contract.number)
      .map(async ({ orderId }) => {
        const requests = await all((page) =>
          listCancellationRequests(orderId, { page, size })
        );
        for (const request of requests.filter((item) => item.confirmed)) {
          for (const item of request.meals ?? []) {
            cancellations.push({
              id: `${request.id}-${item.mealId}`,
              mealId: item.mealId ?? "",
              reason: "REQUEST",
              note: request.reason ?? "",
              requestedAt: at(request.requestedAt),
              recordedBy: "",
              paid:
                (item.refundBasisDeposit ?? 0) + (item.excessPrepayment ?? 0),
              basis: item.refundBasisDeposit ?? 0,
              prepaidExcess: item.excessPrepayment ?? 0,
              rate: item.refundRate ?? 0,
              refund: item.refundAmount ?? 0,
              retained: item.retainedAmount ?? 0,
            });
          }
        }
      })
  );

  const contracted = new Set(contracts.map((contract) => contract.orderId));
  const settlementViews: DemoState["settlementViews"] = {};
  const settlements: DemoState["settlements"] = [];
  const reviews: DemoState["reviews"] = [];
  await Promise.all(
    meals
      .filter(
        (meal) =>
          contracted.has(meal.orderId) && may(ROLE.Consultant, ROLE.Accountant)
      )
      .map(async (meal) => {
        const settlement = await optional(getSettlement(meal.id), undefined);
        if (settlement) {
          settlementViews[meal.id] = {
            payable: settlement.totalPayable ?? 0,
            compensation: settlement.compensation ?? 0,
            paid: settlement.payments ?? 0,
            refunded: settlement.refunds ?? 0,
            balance: settlement.balance ?? 0,
          };
          if (settlement.closed) {
            settlements.push({
              mealId: meal.id,
              status: MEAL_SETTLEMENT_STATUS.Closed,
              closedAt: at(settlement.closedAt),
              closedBy: "",
            });
          }
        }
        if (meal.status !== MEAL_STATUS.Completed) return;
        const review = await optional(getMealReview(meal.id), undefined);
        if (review) {
          reviews.push({
            mealId: meal.id,
            rating: review.rating ?? 0,
            comment: review.comment ?? "",
            enteredBy: "",
            enteredAt: at(review.enteredAt),
          });
        }
      })
  );

  return {
    orders: orders.sort((a, b) => a.createdAt.localeCompare(b.createdAt)),
    meals: meals.sort((a, b) => a.startsAt.localeCompare(b.startsAt)),
    contracts: contracts.sort((a, b) => a.issuedAt.localeCompare(b.issuedAt)),
    confirmations,
    addenda,
    transactions,
    cancellations,
    settlements,
    settlementViews,
    reviews,
  };
}

async function loadOperations(roles: readonly Role[]) {
  const may = (...allowed: Role[]) =>
    roles.includes(ROLE.BranchManager) ||
    allowed.some((role) => roles.includes(role));
  const [issueViews, assignments] = await Promise.all([
    may(ROLE.Storekeeper)
      ? all((page) => listEquipmentIssues({ page, size }))
      : [],
    may(ROLE.HrManager)
      ? all((page) =>
          listStaffAssignments({
            from: day(-90),
            to: day(180),
            cancelled: false,
            page,
            size,
          })
        )
      : [],
  ]);
  const countReports: DemoState["countReports"] = [];
  await Promise.all(
    issueViews
      .filter((issue) => issue.countReportId)
      .map(async (issue) => {
        const count = await optional(
          getEquipmentCount(issue.id ?? ""),
          undefined
        );
        if (!count?.confirmed) return;
        countReports.push({
          mealId: issue.mealId ?? "",
          lines: (count.lines ?? []).map((line) => {
            const issued = issue.lines?.find(
              (item) => item.id === line.issueLineId
            );
            return {
              equipmentName: issued?.nameSnapshot ?? "",
              issued: issued?.quantity ?? 0,
              good: line.returnedGood ?? 0,
              damaged: line.damaged ?? 0,
              lost: line.lost ?? 0,
              customerLiable: line.customerLiableQuantity ?? 0,
              compensationPrice: line.compensationUnitPriceSnapshot ?? 0,
            };
          }),
          counter: "",
          note: [
            ...new Set(
              (count.lines ?? [])
                .map((line) => line.reason?.trim())
                .filter(Boolean)
            ),
          ].join("; "),
          photos: [],
          confirmedAt: at(count.countedAt),
        });
      })
  );
  return {
    issues: issueViews
      .filter((issue) => issue.status !== "CANCELLED")
      .map((issue) => ({
        id: issue.id ?? "",
        mealId: issue.mealId ?? "",
        status: issue.status ?? "DRAFT",
        lines: (issue.lines ?? []).map((line) => ({
          id: line.id ?? "",
          equipmentTypeId: line.equipmentTypeId,
          equipmentName: line.nameSnapshot ?? "",
          quantity: line.quantity ?? line.plannedQuantity ?? 0,
          compensationUnitPriceSnapshot: line.compensationUnitPriceSnapshot,
        })),
        issuedAt: atOrNull(issue.issuedAt),
        issuedBy: null,
      })),
    assignments,
    countReports,
  };
}

export async function loadRemoteState(
  session: Session | null
): Promise<Partial<DemoState>> {
  const staff = session?.kind === "staff";
  const roles = session?.kind === "staff" ? session.roles : [];
  const manager = roles.includes(ROLE.BranchManager);
  const needsOperationalPolicy =
    !manager &&
    (roles.includes(ROLE.HrManager) || roles.includes(ROLE.Storekeeper));
  const [catalogOnly, policy, settings, operationalPolicy] = await Promise.all([
    loadCatalog(staff),
    getBookingPolicy(),
    // The public policy leaves out internal values such as the target food cost.
    manager ? getBusinessSettings() : undefined,
    needsOperationalPolicy ? getOperationalPolicy() : undefined,
  ]);
  // Seats per table is a fixed rule of the specification, not a setting.
  const rules = Object.fromEntries(
    Object.entries(policy).filter(([key]) => key !== "standardSeatsPerTable")
  );
  const catalog = {
    ...catalogOnly,
    businessSettings: {
      effectiveAt: settings?.effectiveAt ?? null,
      updatedBy: null,
      values: {
        ...DEFAULT_BUSINESS_SETTINGS,
        ...rules,
        ...operationalPolicy,
        ...settings?.values,
      },
    },
  };
  if (!session) return catalog;
  const [people, booking, operations] = await Promise.all([
    loadPeople(staff, roles),
    loadBooking(roles, !staff),
    staff ? loadOperations(roles) : undefined,
  ]);
  const recipes = manager ? await loadRecipes(catalog.dishes) : {};
  const phoneOf = new Map(
    people.staff.map((member) => [member.id, member.phone])
  );
  return {
    ...catalog,
    ...people,
    ...booking,
    recipes,
    issues: operations?.issues ?? [],
    countReports: operations?.countReports ?? [],
    staffAssignments: (operations?.assignments ?? []).map((item) => ({
      id: item.id ?? "",
      mealId: item.mealId ?? "",
      staffPhone: phoneOf.get(item.staffId ?? "") ?? "",
      position: item.position ?? "SERVER",
      task: item.task ?? "",
      startsAt: at(item.startsAt),
      endsAt: at(item.endsAt),
    })),
  };
}
